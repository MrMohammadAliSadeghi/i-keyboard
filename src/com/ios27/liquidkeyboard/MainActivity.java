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
import android.view.animation.DecelerateInterpolator;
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
    private static final int REQ_PICK_CUSTOM_BG = 4003;

    private KeyboardPrefs prefs;
    private LinearLayout mainRoot;
    private ScrollView pageHome, subPageScroll;
    private LinearLayout subPageWrapper;
    private LinearLayout pageSetup, pageAppearance, pageLiquidGlass, pageLayout, pageTyping, pageFeedback, pageVoice, pageBackup;
    private LinearLayout[] subPages;
    private int currentSubPage = -1;
    private final java.util.List<LiquidGlassDrawable> mainLiquidDrawables = new java.util.ArrayList<>();
    private final java.util.List<LiquidGlassDrawable> lgDemoDrawables = new java.util.ArrayList<>();
    private float mainLightAngle = 135f, mainLightX = 0.28f, mainLightY = 0.22f;
    private long lastMainLightMs = 0L;
    private android.animation.ValueAnimator lgDemoAnimator = null;

    private TextView tvAppTitle, btnUiFa, btnUiEn, tvSubPageTitle, tvSubBack;
    private LinearLayout langSwitchPill, searchBarBox, btnSubBack, floatingTestBar;
    private ImageView ivSearchIcon, ivSubBackArrow;
    private EditText etSearchSettings, etTestArea, etPinTest;
    private ImageButton fabKeyboard, btnCloseTestBar;

    // Home grouped cards & rows
    private TextView tvGrpKeyboard, tvGrpLook, tvGrpTools;
    private LinearLayout groupCardKeyboard, groupCardLook, groupCardTools;
    private LinearLayout rowNavSetup, rowNavLayout, rowNavTyping, rowNavAppearance, rowNavLiquidGlass, rowNavFeedback, rowNavVoice, rowNavBackup;
    private TextView tvNavSetup, tvNavLayout, tvNavTyping, tvNavAppearance, tvNavLiquidGlass, tvNavFeedback, tvNavVoice, tvNavBackup;
    private TextView tvValSetup, tvValLayout, tvValTyping, tvValAppearance, tvValLiquidGlass, tvValFeedback, tvValVoice, tvValBackup;
    private FrameLayout[] iconBgs;
    private ImageView[] rowIcons, rowChevrons;

    // Sub-page cards & preview
    private LinearLayout[] subCards;
    private LinearLayout subCardLiquidGlassPreview, subCardLiquidGlass;
    private LinearLayout writingLangsContainer;
    private final java.util.List<Switch> writingLangSwitches = new java.util.ArrayList<>();
    private final java.util.List<TextView> writingLangLabels = new java.util.ArrayList<>();
    private final java.util.List<View> writingLangDividers = new java.util.ArrayList<>();
    private LinearLayout previewCardOuter, previewMiniKeyboard;
    private LinearLayout segThemeTrack, segThemeIosTrack, segGlassTrack, segLayoutTrack, segFontTrack, segLightLayerTrack;
    private TextView tvMiniBadge, mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace, mkGo;
    private TextView tvSubSecSetup, tvSetupStatusDetail, tvPreviewHeader, tvThemeStyleHeader;
    private TextView tvThemeModeTitle, tvGlassStyleTitle, tvColorPaletteTitle, tvCustomBgTitle, tvCustomBgDimTitle, tvCustomBgDimVal, tvTouchFxTitle, tvLightLayerTitle, tvGlassLabel;
    private LinearLayout customBgDimRow, liquidGlassDynamicHost;
    private Button btnPickCustomBg, btnClearCustomBg;
    private SeekBar seekCustomBgDim;
    private TextView tvSubSecWritingLangs, tvGlassSurfaceHeader, tvGlassSurfaceMode, tvBlurTitle, tvTintTitle, tvTintVal, tvSurfaceToneTitle, tvBrightnessTitle, tvBrightnessVal;
    private Button btnResetGlassSurface, btnSurfaceToneMinus, btnSurfaceTonePlus;
    private TextView tvLayoutStyleTitle, tvKeyHeightLabel, tvKeyWidthLabel, tvSizeLabel;
    private TextView tvFontTitle, tvFontSizeLabel, tvSoundVolumeLabel, tvHapticStrengthLabel, tvVoiceDesc, tvBackupTitle;
    private TextView tvSwNumberRow, tvSwTopBar, tvSwBottomBorders, tvSwColoredReturn, tvSwAutocorrect, tvSwSuggestions, tvSwSwipe, tvSwPopup, tvSwSound, tvSwHaptic;

    private Button btnEnable, btnSelect, btnMicPermission, btnBackupSettings, btnRestoreSettings, btnResetAllSettings;
    private Button btnThemeAuto, btnThemeDark, btnThemeLight, btnThemeIos272, btnThemeIos273;
    private Button btnGlassFrosted, btnGlassCrystal, btnGlassNeon, btnGlassSmoked;
    private Button btnLayoutIos, btnLayoutGboard, btnLayoutSamsung, btnLayoutSony;
    private Button btnFontSystem, btnFontIos;
    private Button btnFxNone, btnFxBurst, btnFxColorPop, btnFxRipple, btnFxGlow, btnFxSparks, btnFxAurora, btnFxPlasma, btnFxPrism;
    private Button btnLayerOver, btnLayerUnder;

    private SeekBar seekGlass, seekGlassTint, seekSurfaceBrightness, seekKeyHeight, seekKeyWidth, seekSize, seekFontSize, seekSoundVolume, seekHapticStrength;
    private Switch switchNumberRow, switchTopBar, switchBottomBorders, switchColoredReturn, switchAutocorrect, switchSuggestions, switchSwipe, switchPopup, switchSound, switchHaptic;
    private LinearLayout colorSwatchesRow;
    private View[] dividers;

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
    }

    private void bindViews() {
        mainRoot = findViewById(R.id.mainRoot);
        pageHome = findViewById(R.id.pageHome);
        subPageWrapper = findViewById(R.id.subPageWrapper);
        subPageScroll = findViewById(R.id.subPageScroll);

        pageSetup = findViewById(R.id.pageSetup);
        pageAppearance = findViewById(R.id.pageAppearance);
        pageLiquidGlass = findViewById(R.id.pageLiquidGlass);
        pageLayout = findViewById(R.id.pageLayout);
        pageTyping = findViewById(R.id.pageTyping);
        pageFeedback = findViewById(R.id.pageFeedback);
        pageVoice = findViewById(R.id.pageVoice);
        pageBackup = findViewById(R.id.pageBackup);
        subPages = new LinearLayout[]{pageSetup, pageLayout, pageTyping, pageAppearance, pageFeedback, pageVoice, pageBackup, pageLiquidGlass};

        tvAppTitle = findViewById(R.id.tvAppTitle);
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
        rowNavLiquidGlass = findViewById(R.id.rowNavLiquidGlass);
        rowNavFeedback = findViewById(R.id.rowNavFeedback);
        rowNavVoice = findViewById(R.id.rowNavVoice);
        rowNavBackup = findViewById(R.id.rowNavBackup);

        tvNavSetup = findViewById(R.id.tvNavSetup);
        tvNavLayout = findViewById(R.id.tvNavLayout);
        tvNavTyping = findViewById(R.id.tvNavTyping);
        tvNavAppearance = findViewById(R.id.tvNavAppearance);
        tvNavLiquidGlass = findViewById(R.id.tvNavLiquidGlass);
        tvNavFeedback = findViewById(R.id.tvNavFeedback);
        tvNavVoice = findViewById(R.id.tvNavVoice);
        tvNavBackup = findViewById(R.id.tvNavBackup);

        tvValSetup = findViewById(R.id.tvValSetup);
        tvValLayout = findViewById(R.id.tvValLayout);
        tvValTyping = findViewById(R.id.tvValTyping);
        tvValAppearance = findViewById(R.id.tvValAppearance);
        tvValLiquidGlass = findViewById(R.id.tvValLiquidGlass);
        tvValFeedback = findViewById(R.id.tvValFeedback);
        tvValVoice = findViewById(R.id.tvValVoice);
        tvValBackup = findViewById(R.id.tvValBackup);

        iconBgs = new FrameLayout[]{
                findViewById(R.id.iconBgSetup), findViewById(R.id.iconBgLayout), findViewById(R.id.iconBgTyping),
                findViewById(R.id.iconBgAppearance), findViewById(R.id.iconBgLiquidGlass), findViewById(R.id.iconBgFeedback), findViewById(R.id.iconBgVoice), findViewById(R.id.iconBgBackup)
        };
        rowIcons = new ImageView[]{
                findViewById(R.id.ivIconSetup), findViewById(R.id.ivIconLayout), findViewById(R.id.ivIconTyping),
                findViewById(R.id.ivIconAppearance), findViewById(R.id.ivIconLiquidGlass), findViewById(R.id.ivIconFeedback), findViewById(R.id.ivIconVoice), findViewById(R.id.ivIconBackup)
        };
        rowChevrons = new ImageView[]{
                findViewById(R.id.chevNavSetup), findViewById(R.id.chevNavLayout), findViewById(R.id.chevNavTyping),
                findViewById(R.id.chevNavAppearance), findViewById(R.id.chevNavLiquidGlass), findViewById(R.id.chevNavFeedback), findViewById(R.id.chevNavVoice), findViewById(R.id.chevNavBackup)
        };

        subCardLiquidGlassPreview = findViewById(R.id.subCardLiquidGlassPreview);
        subCardLiquidGlass = findViewById(R.id.subCardLiquidGlass);
        subCards = new LinearLayout[]{
                findViewById(R.id.subCardSetup), findViewById(R.id.subCardWritingLangs), findViewById(R.id.previewCardOuter),
                findViewById(R.id.subCardAppearance), findViewById(R.id.subCardGlassSurface),
                subCardLiquidGlassPreview, subCardLiquidGlass,
                findViewById(R.id.subCardLayout), findViewById(R.id.subCardTyping), findViewById(R.id.subCardFeedback),
                findViewById(R.id.subCardVoice), findViewById(R.id.subCardBackup)
        };
        writingLangsContainer = findViewById(R.id.writingLangsContainer);
        liquidGlassDynamicHost = findViewById(R.id.liquidGlassDynamicHost);
        tvSubSecWritingLangs = findViewById(R.id.tvSubSecWritingLangs);
        tvGlassSurfaceHeader = findViewById(R.id.tvGlassSurfaceHeader);
        tvGlassSurfaceMode = findViewById(R.id.tvGlassSurfaceMode);
        btnResetGlassSurface = findViewById(R.id.btnResetGlassSurface);
        tvBlurTitle = findViewById(R.id.tvBlurTitle);
        tvTintTitle = findViewById(R.id.tvTintTitle);
        tvTintVal = findViewById(R.id.tvTintVal);
        tvSurfaceToneTitle = findViewById(R.id.tvSurfaceToneTitle);
        btnSurfaceToneMinus = findViewById(R.id.btnSurfaceToneMinus);
        btnSurfaceTonePlus = findViewById(R.id.btnSurfaceTonePlus);
        tvBrightnessTitle = findViewById(R.id.tvBrightnessTitle);
        tvBrightnessVal = findViewById(R.id.tvBrightnessVal);
        previewCardOuter = findViewById(R.id.previewCardOuter);
        previewMiniKeyboard = findViewById(R.id.previewMiniKeyboard);
        tvMiniBadge = findViewById(R.id.tvMiniBadge);
        mk1 = findViewById(R.id.mk1); mk2 = findViewById(R.id.mk2); mk3 = findViewById(R.id.mk3); mk4 = findViewById(R.id.mk4);
        mk5 = findViewById(R.id.mk5); mk6 = findViewById(R.id.mk6); mk7 = findViewById(R.id.mk7); mk8 = findViewById(R.id.mk8);
        mk123 = findViewById(R.id.mk123); mkSpace = findViewById(R.id.mkSpace); mkGo = findViewById(R.id.mkGo);

        segThemeTrack = findViewById(R.id.segThemeTrack);
        segThemeIosTrack = findViewById(R.id.segThemeIosTrack);
        segGlassTrack = findViewById(R.id.segGlassTrack);
        segLayoutTrack = findViewById(R.id.segLayoutTrack);
        segFontTrack = findViewById(R.id.segFontTrack);
        segLightLayerTrack = findViewById(R.id.segLightLayerTrack);

        tvSubSecSetup = findViewById(R.id.tvSubSecSetup);
        tvSetupStatusDetail = findViewById(R.id.tvSetupStatusDetail);
        tvPreviewHeader = findViewById(R.id.tvPreviewHeader);
        tvThemeStyleHeader = findViewById(R.id.tvThemeStyleHeader);
        tvThemeModeTitle = findViewById(R.id.tvThemeModeTitle);
        tvGlassStyleTitle = findViewById(R.id.tvGlassStyleTitle);
        tvColorPaletteTitle = findViewById(R.id.tvColorPaletteTitle);
        tvCustomBgTitle = findViewById(R.id.tvCustomBgTitle);
        tvCustomBgDimTitle = findViewById(R.id.tvCustomBgDimTitle);
        tvCustomBgDimVal = findViewById(R.id.tvCustomBgDimVal);
        customBgDimRow = findViewById(R.id.customBgDimRow);
        btnPickCustomBg = findViewById(R.id.btnPickCustomBg);
        btnClearCustomBg = findViewById(R.id.btnClearCustomBg);
        seekCustomBgDim = findViewById(R.id.seekCustomBgDim);
        tvTouchFxTitle = findViewById(R.id.tvTouchFxTitle);
        tvLightLayerTitle = findViewById(R.id.tvLightLayerTitle);
        tvGlassLabel = findViewById(R.id.tvGlassLabel);
        tvLayoutStyleTitle = findViewById(R.id.tvLayoutStyleTitle);
        tvKeyHeightLabel = findViewById(R.id.tvKeyHeightLabel);
        tvKeyWidthLabel = findViewById(R.id.tvKeyWidthLabel);
        tvSizeLabel = findViewById(R.id.tvSizeLabel);
        tvFontTitle = findViewById(R.id.tvFontTitle);
        tvFontSizeLabel = findViewById(R.id.tvFontSizeLabel);
        tvSoundVolumeLabel = findViewById(R.id.tvSoundVolumeLabel);
        tvHapticStrengthLabel = findViewById(R.id.tvHapticStrengthLabel);
        tvVoiceDesc = findViewById(R.id.tvVoiceDesc);
        tvBackupTitle = findViewById(R.id.tvBackupTitle);

        tvSwNumberRow = findViewById(R.id.tvSwNumberRow);
        tvSwTopBar = findViewById(R.id.tvSwTopBar);
        tvSwBottomBorders = findViewById(R.id.tvSwBottomBorders);
        tvSwColoredReturn = findViewById(R.id.tvSwColoredReturn);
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
        btnResetAllSettings = findViewById(R.id.btnResetAllSettings);
        btnThemeAuto = findViewById(R.id.btnThemeAuto);
        btnThemeDark = findViewById(R.id.btnThemeDark);
        btnThemeLight = findViewById(R.id.btnThemeLight);
        btnThemeIos272 = findViewById(R.id.btnThemeIos272);
        btnThemeIos273 = findViewById(R.id.btnThemeIos273);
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
        btnFxBurst = findViewById(R.id.btnFxBurst);
        btnFxColorPop = findViewById(R.id.btnFxColorPop);
        btnFxRipple = findViewById(R.id.btnFxRipple);
        btnFxGlow = findViewById(R.id.btnFxGlow);
        btnFxSparks = findViewById(R.id.btnFxSparks);
        btnFxAurora = findViewById(R.id.btnFxAurora);
        btnFxPlasma = findViewById(R.id.btnFxPlasma);
        btnFxPrism = findViewById(R.id.btnFxPrism);
        btnLayerOver = findViewById(R.id.btnLayerOver);
        btnLayerUnder = findViewById(R.id.btnLayerUnder);

        seekGlass = findViewById(R.id.seekGlass);
        seekGlassTint = findViewById(R.id.seekGlassTint);
        seekSurfaceBrightness = findViewById(R.id.seekSurfaceBrightness);
        seekKeyHeight = findViewById(R.id.seekKeyHeight);
        seekKeyWidth = findViewById(R.id.seekKeyWidth);
        seekSize = findViewById(R.id.seekSize);
        seekFontSize = findViewById(R.id.seekFontSize);
        seekSoundVolume = findViewById(R.id.seekSoundVolume);
        seekHapticStrength = findViewById(R.id.seekHapticStrength);

        switchNumberRow = findViewById(R.id.switchNumberRow);
        switchTopBar = findViewById(R.id.switchTopBar);
        switchBottomBorders = findViewById(R.id.switchBottomBorders);
        switchColoredReturn = findViewById(R.id.switchColoredReturn);
        switchAutocorrect = findViewById(R.id.switchAutocorrect);
        switchSuggestions = findViewById(R.id.switchSuggestions);
        switchSwipe = findViewById(R.id.switchSwipe);
        switchPopup = findViewById(R.id.switchPopup);
        switchSound = findViewById(R.id.switchSound);
        switchHaptic = findViewById(R.id.switchHaptic);
        etPinTest = findViewById(R.id.etPinTest);
        colorSwatchesRow = findViewById(R.id.colorSwatchesRow);

        dividers = new View[]{
                findViewById(R.id.hDiv1), findViewById(R.id.hDiv2), findViewById(R.id.hDiv3), findViewById(R.id.hDiv3b), findViewById(R.id.hDiv4),
                findViewById(R.id.divAp1), findViewById(R.id.divAp2), findViewById(R.id.divAp3), findViewById(R.id.divAp3b), findViewById(R.id.divAp4), findViewById(R.id.divGs2), findViewById(R.id.divLgMain),
                findViewById(R.id.divL1), findViewById(R.id.divL2), findViewById(R.id.divL3), findViewById(R.id.divL4),
                findViewById(R.id.divT1), findViewById(R.id.divT2), findViewById(R.id.divT3),
                findViewById(R.id.divF1), findViewById(R.id.divF2)
        };
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (prefs != null && prefs.isLiquidGlassEnabled() && prefs.isLgDynamicLight() && !prefs.isLgFrostedCompare() && mainRoot != null) {
            int act = ev.getActionMasked();
            if (act == android.view.MotionEvent.ACTION_DOWN || act == android.view.MotionEvent.ACTION_MOVE) {
                long now = android.os.SystemClock.uptimeMillis();
                if (act == android.view.MotionEvent.ACTION_DOWN || now - lastMainLightMs >= 24L) {
                    lastMainLightMs = now;
                    int rw = Math.max(1, mainRoot.getWidth());
                    int rh = Math.max(1, mainRoot.getHeight());
                    mainLightX = Math.max(0f, Math.min(1f, ev.getRawX() / rw));
                    mainLightY = Math.max(0f, Math.min(1f, ev.getRawY() / rh));
                    mainLightAngle = (float) (Math.atan2(mainLightY - 0.5, mainLightX - 0.5) * (180.0 / Math.PI) + 180.0);
                    for (int i = 0; i < mainLiquidDrawables.size(); i++) {
                        mainLiquidDrawables.get(i).setLightState(mainLightAngle, mainLightX, mainLightY);
                    }
                    for (int i = 0; i < lgDemoDrawables.size(); i++) {
                        lgDemoDrawables.get(i).setLightState(mainLightAngle, mainLightX, mainLightY);
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    private void wireNavigation() {
        rowNavSetup.setOnClickListener(v -> openSubPage(0));
        rowNavLayout.setOnClickListener(v -> openSubPage(1));
        rowNavTyping.setOnClickListener(v -> openSubPage(2));
        rowNavAppearance.setOnClickListener(v -> openSubPage(3));
        rowNavFeedback.setOnClickListener(v -> openSubPage(4));
        rowNavVoice.setOnClickListener(v -> openSubPage(5));
        rowNavBackup.setOnClickListener(v -> openSubPage(6));
        if (rowNavLiquidGlass != null) rowNavLiquidGlass.setOnClickListener(v -> openSubPage(7));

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
        LinearLayout[] rows = {rowNavSetup, rowNavLayout, rowNavTyping, rowNavAppearance, rowNavLiquidGlass, rowNavFeedback, rowNavVoice, rowNavBackup};
        String[] keywords = {
                "setup enable language فعال زبان راه‌اندازی",
                "layout sizing gboard samsung sony border number bar چیدمان ابعاد جی‌بورد سامسونگ سونی اعداد حاشیه",
                "font typing autocorrect swipe suggest فونت تایپ کشیدنی اصلاح پیشنهاد",
                "appearance theme dark light glass color blur effect background photo burst plasma wallpaper ظاهر تم شیشه رنگ جلوه نوری پس‌زمینه عکس انفجار پلاسما",
                "liquid glass lens refraction rim blur opacity shadow saturate frosted ios7 لیکویید شیشه مایع شکست نور عدسی لبه شفافیت اشباع سایه",
                "sound haptic vibration popup pin صدا لرزش آیفون حباب",
                "voice mic speech تایپ صوتی میکروفون گفتار",
                "backup restore reset json export import پشتیبان بکاپ بازیابی بازنشانی ریست"
        };
        for (int i = 0; i < rows.length; i++) {
            if (rows[i] == null) continue;
            boolean match = q.isEmpty() || keywords[i].contains(q);
            rows[i].setVisibility(match ? View.VISIBLE : View.GONE);
        }
        boolean anyK = rowNavSetup.getVisibility() == View.VISIBLE || rowNavLayout.getVisibility() == View.VISIBLE || rowNavTyping.getVisibility() == View.VISIBLE;
        boolean anyL = rowNavAppearance.getVisibility() == View.VISIBLE
                || (rowNavLiquidGlass != null && rowNavLiquidGlass.getVisibility() == View.VISIBLE)
                || rowNavFeedback.getVisibility() == View.VISIBLE;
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
        refreshAllSwitchVisuals(prefs.isEffectiveDark(this));
        subPageScroll.post(() -> refreshAllSwitchVisuals(prefs.isEffectiveDark(this)));
        updateSubPageTitle();
        subPageScroll.scrollTo(0, 0);

        boolean rtl = !"en".equals(prefs.getUiLanguage());
        float slideFrom = rtl ? -dp(48) : dp(48);
        subPageWrapper.setVisibility(View.VISIBLE);
        subPageWrapper.setAlpha(0f);
        subPageWrapper.setTranslationX(slideFrom);
        subPageWrapper.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator(2f))
                .start();

        pageHome.animate()
                .alpha(0f)
                .setDuration(140)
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

        pageHome.setVisibility(View.VISIBLE);
        pageHome.setAlpha(0f);
        pageHome.animate().alpha(1f).setDuration(200).start();

        subPageWrapper.animate()
                .alpha(0f)
                .translationX(slideOut)
                .setDuration(190)
                .setInterpolator(new DecelerateInterpolator(2f))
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

        btnBackupSettings.setOnClickListener(v -> launchBackupPicker());

        btnRestoreSettings.setOnClickListener(v -> launchRestorePicker());

        if (btnResetAllSettings != null) {
            btnResetAllSettings.setOnClickListener(v -> showResetAllDialog());
        }

        btnThemeAuto.setOnClickListener(v -> { prefs.setThemeMode("auto"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnThemeDark.setOnClickListener(v -> { prefs.setThemeMode("dark"); prefs.setDark(true); updateThemeAndColorUI(true); });
        btnThemeLight.setOnClickListener(v -> { prefs.setThemeMode("light"); prefs.setDark(false); updateThemeAndColorUI(false); });
        btnThemeIos272.setOnClickListener(v -> { prefs.setThemeMode("ios272"); prefs.setDark(false); updateThemeAndColorUI(false); });
        btnThemeIos273.setOnClickListener(v -> { prefs.setThemeMode("ios273"); prefs.setDark(false); updateThemeAndColorUI(false); });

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
        btnFxBurst.setOnClickListener(v -> { prefs.setTouchEffect("burst"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxColorPop.setOnClickListener(v -> { prefs.setTouchEffect("colorpop"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxRipple.setOnClickListener(v -> { prefs.setTouchEffect("ripple"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxGlow.setOnClickListener(v -> { prefs.setTouchEffect("glow"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxSparks.setOnClickListener(v -> { prefs.setTouchEffect("sparks"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxAurora.setOnClickListener(v -> { prefs.setTouchEffect("aurora"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxPlasma.setOnClickListener(v -> { prefs.setTouchEffect("plasma"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxPrism.setOnClickListener(v -> { prefs.setTouchEffect("prism"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayerOver.setOnClickListener(v -> { prefs.setLightEffectLayer("over"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayerUnder.setOnClickListener(v -> { prefs.setLightEffectLayer("under"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        if (btnPickCustomBg != null) {
            btnPickCustomBg.setOnClickListener(v -> launchCustomBgPicker());
        }
        if (btnClearCustomBg != null) {
            btnClearCustomBg.setOnClickListener(v -> {
                try {
                    java.io.File f = KeyboardPrefs.getCustomBgFile(this);
                    if (f.exists()) f.delete();
                } catch (Throwable ignored) {}
                prefs.setHasCustomBg(false);
                prefs.bumpCustomBgVersion();
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Custom background removed ✓" : "پس‌زمینه دلخواه حذف شد ✓", Toast.LENGTH_SHORT).show();
            });
        }
        if (seekCustomBgDim != null) {
            seekCustomBgDim.setProgress(prefs.getCustomBgDim());
            seekCustomBgDim.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar sb, int p, boolean u) {
                    prefs.setCustomBgDim(p);
                    updateSliderLabels();
                    updateMiniPreview();
                }
                @Override public void onStartTrackingTouch(SeekBar sb) {}
                @Override public void onStopTrackingTouch(SeekBar sb) {}
            });
        }

        // Switches + full row tap
        int[] rowIds = {R.id.row_switchNumberRow, R.id.row_switchTopBar, R.id.row_switchBottomBorders, R.id.row_switchColoredReturn,
                R.id.row_switchAutocorrect, R.id.row_switchSuggestions, R.id.row_switchSwipe,
                R.id.row_switchPopup, R.id.row_switchSound, R.id.row_switchHaptic};
        Switch[] rowSws = {switchNumberRow, switchTopBar, switchBottomBorders, switchColoredReturn,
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
        switchColoredReturn.setChecked(prefs.isColoredReturnEnabled());
        switchAutocorrect.setChecked(prefs.isAutocorrectEnabled());
        switchSuggestions.setChecked(prefs.isSuggestionsEnabled());
        switchSwipe.setChecked(prefs.isSwipeEnabled());
        switchPopup.setChecked(prefs.isPopupEnabled());
        switchSound.setChecked(prefs.isSoundEnabled());
        switchHaptic.setChecked(prefs.isHapticEnabled());

        switchNumberRow.setOnCheckedChangeListener((b, c) -> { prefs.setNumberRowEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchTopBar.setOnCheckedChangeListener((b, c) -> { prefs.setTopBarEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchBottomBorders.setOnCheckedChangeListener((b, c) -> { prefs.setBottomRowBordersEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchColoredReturn.setOnCheckedChangeListener((b, c) -> { prefs.setColoredReturnEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchAutocorrect.setOnCheckedChangeListener((b, c) -> { prefs.setAutocorrectEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchSuggestions.setOnCheckedChangeListener((b, c) -> { prefs.setSuggestionsEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchSwipe.setOnCheckedChangeListener((b, c) -> { prefs.setSwipeEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchPopup.setOnCheckedChangeListener((b, c) -> { prefs.setPopupEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchSound.setOnCheckedChangeListener((b, c) -> { prefs.setSoundEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });
        switchHaptic.setOnCheckedChangeListener((b, c) -> { prefs.setHapticEnabled(c); syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this)); });

        buildWritingLanguagesRows();

        // Sliders & Glass/Surface Controls
        seekGlass.setProgress(prefs.getBlurAmount());
        seekGlassTint.setProgress(prefs.getGlassTint());
        seekSurfaceBrightness.setProgress(prefs.getSurfaceBrightness());

        seekGlassTint.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setGlassTint(p); updateSliderLabels(); updateMiniPreview(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekSurfaceBrightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setSurfaceBrightness(p); updateSliderLabels(); updateMiniPreview(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        btnSurfaceToneMinus.setOnClickListener(v -> {
            int next = Math.max(0, prefs.getSurfaceBrightness() - 5);
            prefs.setSurfaceBrightness(next);
            seekSurfaceBrightness.setProgress(next);
            updateSliderLabels();
            updateMiniPreview();
        });
        btnSurfaceTonePlus.setOnClickListener(v -> {
            int next = Math.min(100, prefs.getSurfaceBrightness() + 5);
            prefs.setSurfaceBrightness(next);
            seekSurfaceBrightness.setProgress(next);
            updateSliderLabels();
            updateMiniPreview();
        });
        btnResetGlassSurface.setOnClickListener(v -> {
            prefs.resetGlassSurfaceDefaults();
            seekGlass.setProgress(prefs.getBlurAmount());
            seekGlassTint.setProgress(prefs.getGlassTint());
            seekSurfaceBrightness.setProgress(prefs.getSurfaceBrightness());
            buildLiquidGlassSettingsUI(prefs.isEffectiveDark(this));
            updateSliderLabels();
            updateMiniPreview();
        });
        seekKeyHeight.setProgress(Math.max(0, Math.min(65, prefs.getKeyHeight() - 75)));
        seekKeyWidth.setProgress(Math.max(0, Math.min(60, prefs.getKeyWidth() - 70)));
        seekSize.setProgress(Math.max(0, Math.min(50, prefs.getKeyboardSize() - 85)));
        seekFontSize.setProgress(Math.max(0, Math.min(65, prefs.getFontSize() - 80)));
        seekSoundVolume.setProgress(prefs.getSoundVolume());
        seekHapticStrength.setProgress(Math.max(0, Math.min(90, prefs.getHapticStrength() - 10)));
        seekSoundVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) { prefs.setSoundVolume(p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        seekGlass.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setGlassIntensity(p); updateSliderLabels(); updateMiniPreview(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekKeyHeight.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyHeight(75 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekKeyWidth.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyWidth(70 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyboardSize(85 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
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
        if (tvNavLiquidGlass != null) tvNavLiquidGlass.setText(en ? "Liquid Glass Mode" : "حالت Liquid Glass");
        tvNavFeedback.setText(en ? "Sound & Haptics" : "صدا و لرزش");
        tvNavVoice.setText(en ? "Voice Typing" : "تایپ صوتی");
        tvNavBackup.setText(en ? "Backup & Reset" : "پشتیبان‌گیری و بازنشانی");

        tvSubSecSetup.setText(en ? "KEYBOARD ACTIVATION" : "فعال‌سازی کیبورد");
        tvSubSecWritingLangs.setText(en ? "WRITING LANGUAGES" : "زبان‌های نوشتار");
        tvGlassSurfaceHeader.setText(en ? "GLASS & SURFACE" : "شیشه و سطح");
        btnResetGlassSurface.setText(en ? "Reset" : "بازنشانی");
        tvBlurTitle.setText(en ? "Blur" : "بلور (Blur)");
        tvTintTitle.setText(en ? "Tint" : "ته‌رنگ");
        tvSurfaceToneTitle.setText(en ? "Surface tone" : "تُن سطح (Surface tone)");
        tvBrightnessTitle.setText(en ? "Brightness" : "روشنایی (Brightness)");
        for (int i = 0; i < writingLangLabels.size() && i < KeyboardPrefs.ALL_WRITING_LANGS.length; i++) {
            writingLangLabels.get(i).setText(KeyboardLayouts.getLanguageDisplayName(KeyboardPrefs.ALL_WRITING_LANGS[i], en));
        }
        buildWritingLanguagesRows();
        btnEnable.setText(en ? "1. Enable" : "۱. فعال‌سازی");
        btnSelect.setText(en ? "2. Select" : "۲. انتخاب کیبورد");

        tvPreviewHeader.setText(en ? "PREVIEW" : "پیش‌نمایش");
        tvThemeStyleHeader.setText(en ? "THEME & STYLE" : "تم و سبک");
        tvThemeModeTitle.setText(en ? "Keyboard Theme" : "تم کیبورد");
        btnThemeAuto.setText(en ? "System Auto" : "خودکار سیستم");
        btnThemeDark.setText(en ? "Dark" : "تیره");
        btnThemeLight.setText(en ? "Light" : "روشن");
        if (btnThemeIos272 != null) btnThemeIos272.setText(en ? "iOS 27.2 White" : "سفید iOS 27.2");
        if (btnThemeIos273 != null) btnThemeIos273.setText(en ? "iOS 27.3 White" : "سفید iOS 27.3");

        tvGlassStyleTitle.setText(en ? "Liquid Glass Style" : "سبک شیشه مایع");
        btnGlassFrosted.setText(en ? "Liquid" : "شیشه مایع");
        btnGlassCrystal.setText(en ? "Crystal" : "کریستال");
        btnGlassNeon.setText(en ? "Neon" : "نئون");
        btnGlassSmoked.setText(en ? "Smoked" : "دودی");

        tvColorPaletteTitle.setText(en ? "Theme Color (10 Colors)" : "رنگ تم (۱۰ رنگ)");
        if (tvCustomBgTitle != null) tvCustomBgTitle.setText(en ? "Custom Background Photo" : "تصویر پس‌زمینه دلخواه");
        if (btnPickCustomBg != null) btnPickCustomBg.setText(en ? "🖼️ Choose Photo" : "🖼️ انتخاب عکس از گالری");
        if (btnClearCustomBg != null) btnClearCustomBg.setText(en ? "Remove" : "حذف عکس");
        if (tvCustomBgDimTitle != null) tvCustomBgDimTitle.setText(en ? "Background dim overlay" : "تیرگی روی عکس پس‌زمینه");
        tvTouchFxTitle.setText(en ? "Key Touch Graphics & Light Effect" : "جلوه نوری و گرافیکی کلیدها");
        btnFxNone.setText(en ? "Off" : "خاموش");
        btnFxBurst.setText(en ? "Key Burst" : "انفجار کلید");
        btnFxColorPop.setText(en ? "Color Pop" : "رنگ متغیر");
        btnFxRipple.setText(en ? "Ripple" : "موج نوری");
        btnFxGlow.setText(en ? "Neon Glow" : "هاله نئون");
        btnFxSparks.setText(en ? "Sparks" : "جرقه");
        btnFxAurora.setText(en ? "Aurora" : "شفق قطبی");
        btnFxPlasma.setText(en ? "Plasma" : "پلاسما");
        btnFxPrism.setText(en ? "Prism" : "منشور نوری");
        tvLightLayerTitle.setText(en ? "Light Effect Layer" : "موقعیت افکت نوری");
        btnLayerOver.setText(en ? "Over Keys" : "روی کلیدها");
        btnLayerUnder.setText(en ? "Under Keys" : "زیر کلیدها");

        tvLayoutStyleTitle.setText(en ? "Keyboard Layout Style" : "سبک چیدمان کیبورد");
        btnLayoutIos.setText("iOS 27");
        btnLayoutGboard.setText(en ? "Gboard" : "جی‌بورد");
        btnLayoutSamsung.setText(en ? "Samsung" : "سامسونگ");
        btnLayoutSony.setText(en ? "Sony" : "سونی");

        tvSwNumberRow.setText(en ? "Number row on top" : "ردیف اعداد در بالای کیبورد");
        tvSwTopBar.setText(en ? "Top toolbar (Settings, Mic, Paste)" : "نوار ابزار بالا (تنظیمات، میکروفون، پیست)");
        tvSwBottomBorders.setText(en ? "Glass borders on bottom row, Shift & Delete" : "حاشیه شیشه‌ای کلیدهای پایین، شیفت و پاک‌کن");
        if (tvSwColoredReturn != null) tvSwColoredReturn.setText(en ? "Colored Enter key (matches theme)" : "کلید خط بعد رنگی (هماهنگ با رنگ تم)");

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
                ? "Export all keyboard settings & learned words to a JSON backup file, restore anytime, or reset everything to defaults."
                : "از تمام تنظیمات ظاهری، چیدمان، جلوه نوری، صدا و کلمات یادگرفته‌شده فایل پشتیبان (JSON) تهیه کنید، بازیابی نمایید یا به حالت پیش‌فرض بازنشانی کنید.");
        btnBackupSettings.setText(en ? "💾 Backup Settings" : "💾 پشتیبان‌گیری از تنظیمات");
        btnRestoreSettings.setText(en ? "♻️ Restore Settings" : "♻️ بازیابی تنظیمات از فایل");
        if (btnResetAllSettings != null) {
            btnResetAllSettings.setText(en ? "🔄 Reset All Settings" : "🔄 بازنشانی همه تنظیمات به پیش‌فرض");
        }

        updateSubPageTitle();
        updateSliderLabels();
        updateHomeValueSummaries();
    }

    private void updateSubPageTitle() {
        boolean en = "en".equals(prefs.getUiLanguage());
        String[] titlesFa = {"راه‌اندازی و زبان‌ها", "چیدمان و ابعاد", "فونت و تایپ هوشمند", "ظاهر و شیشه مایع", "صدا و لرزش", "تایپ صوتی", "پشتیبان‌گیری و بازنشانی", "حالت Liquid Glass"};
        String[] titlesEn = {"Setup & Languages", "Layout & Sizing", "Font & Smart Typing", "Appearance", "Sound & Haptics", "Voice Typing", "Backup & Reset", "Liquid Glass Mode"};
        if (currentSubPage >= 0 && currentSubPage < titlesFa.length) {
            tvSubPageTitle.setText(en ? titlesEn[currentSubPage] : titlesFa[currentSubPage]);
        }
    }

    private void updateSliderLabels() {
        boolean en = "en".equals(prefs.getUiLanguage());
        tvGlassLabel.setText(prefs.getBlurAmount() + "%");
        if (tvTintVal != null) tvTintVal.setText(prefs.getGlassTint() + "%");
        if (tvBrightnessVal != null) tvBrightnessVal.setText(prefs.getSurfaceBrightness() + "%");
        if (tvCustomBgDimVal != null) tvCustomBgDimVal.setText(prefs.getCustomBgDim() + "%");
        if (tvGlassSurfaceMode != null) {
            String gs = prefs.getGlassStyle();
            boolean darkNow = prefs.isEffectiveDark(this);
            String gsName;
            if ("crystal".equals(gs)) gsName = en ? "Crystal" : "کریستال";
            else if ("neon".equals(gs)) gsName = en ? "Neon" : "نئون";
            else if ("smoked".equals(gs)) gsName = en ? "Smoked" : "دودی";
            else gsName = en ? "Classic" : "کلاسیک";
            String modeName = darkNow ? (en ? "Dark" : "تیره") : (en ? "Light" : "روشن");
            tvGlassSurfaceMode.setText(gsName + " • " + modeName);
        }
        tvKeyHeightLabel.setText((en ? "Vertical key size: " : "اندازه عمودی کلیدها: ") + prefs.getKeyHeight() + "%");
        tvKeyWidthLabel.setText((en ? "Horizontal key size: " : "اندازه افقی کلیدها: ") + prefs.getKeyWidth() + "%");
        tvSizeLabel.setText((en ? "Overall keyboard size: " : "اندازه کلی کیبورد: ") + prefs.getKeyboardSize() + "%");
        tvFontSizeLabel.setText((en ? "Key font size: " : "اندازه فونت کلیدها: ") + prefs.getFontSize() + "%");
        if (tvSoundVolumeLabel != null) tvSoundVolumeLabel.setText((en ? "Key click volume: " : "میزان صدای کلیدها: ") + prefs.getSoundVolume() + "%");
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

        if (tvValLiquidGlass != null) {
            if (!prefs.isLiquidGlassEnabled()) {
                tvValLiquidGlass.setText(en ? "Off" : "خاموش");
            } else if (prefs.isLgFrostedCompare()) {
                tvValLiquidGlass.setText("iOS 7");
            } else {
                String p = prefs.getLgPreset();
                String pn = "balanced".equals(p) ? "Balanced"
                        : ("tinted".equals(p) ? "Tinted"
                        : ("thick".equals(p) ? "Thick"
                        : ("custom".equals(p) ? (en ? "Custom" : "سفارشی") : "Clear")));
                tvValLiquidGlass.setText(pn + " • " + prefs.getLgRefraction() + "px");
            }
        }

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

    private boolean isMainLiquidUiActive() {
        return prefs != null && prefs.isLiquidGlassEnabled() && prefs.isLgSettingsUiEnabled();
    }

    private GradientDrawable makeAmbientBackdrop(boolean dark, int accent) {
        if (isMainLiquidUiActive()) {
            int r = Color.red(accent), g = Color.green(accent), b = Color.blue(accent);
            int[] cols = dark
                    ? new int[]{
                            Color.rgb(Math.min(40, 12 + r / 9), Math.min(44, 16 + g / 9), Math.min(64, 28 + b / 7)),
                            Color.parseColor("#0B1020"),
                            Color.rgb(Math.min(36, 14 + b / 10), Math.min(28, 12 + r / 11), Math.min(54, 24 + g / 9))
                    }
                    : new int[]{
                            Color.parseColor("#DCEBFF"),
                            Color.parseColor("#EEF2FF"),
                            Color.parseColor("#FCE8F3")
                    };
            return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, cols);
        }
        int[] cols = dark
                ? new int[]{Color.parseColor("#000000"), Color.parseColor("#000000")}
                : new int[]{Color.parseColor("#F2F2F7"), Color.parseColor("#EFEFF4")};
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, cols);
    }

    private android.graphics.drawable.Drawable makeCardDrawable(boolean dark, float radiusDp) {
        if (isMainLiquidUiActive()) {
            float d = getResources().getDisplayMetrics().density;
            LiquidGlassDrawable.Config cfg = LiquidGlassDrawable.Config.fromPrefs(
                    prefs, dark, d, Math.max(24f, radiusDp), false, false);
            cfg.opacity = dark ? Math.max(0.14f, Math.min(0.45f, cfg.opacity * 0.72f))
                               : Math.max(0.42f, Math.min(0.86f, cfg.opacity + 0.32f));
            cfg.lightAngleDeg = mainLightAngle;
            cfg.lightXFrac = mainLightX;
            cfg.lightYFrac = mainLightY;
            LiquidGlassDrawable lgd = new LiquidGlassDrawable(cfg);
            mainLiquidDrawables.add(lgd);
            return lgd;
        }
        GradientDrawable d = new GradientDrawable();
        d.setColor(dark ? Color.parseColor("#1C1C1E") : Color.parseColor("#FFFFFF"));
        d.setStroke(dp(0.75f), dark ? Color.parseColor("#18FFFFFF") : Color.parseColor("#0F000000"));
        d.setCornerRadius(dp(Math.max(26f, radiusDp)));
        return d;
    }

    private GradientDrawable makeSegmentTrack(boolean dark) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(dark ? (isMainLiquidUiActive() ? Color.parseColor("#26FFFFFF") : Color.parseColor("#2C2C2E"))
                        : (isMainLiquidUiActive() ? Color.parseColor("#220F172A") : Color.parseColor("#E5E5EA")));
        d.setCornerRadius(dp(14));
        return d;
    }

    private GradientDrawable makeSegmentActive(boolean dark) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#2B9BFF"), Color.parseColor("#0A84FF"), Color.parseColor("#006AE0")});
        d.setStroke(dp(0.95f), Color.parseColor("#78FFFFFF"));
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

    private android.graphics.drawable.Drawable makeGlassPill(boolean dark, float radiusDp) {
        if (isMainLiquidUiActive()) {
            float d = getResources().getDisplayMetrics().density;
            LiquidGlassDrawable.Config cfg = LiquidGlassDrawable.Config.fromPrefs(
                    prefs, dark, d, radiusDp, false, false);
            cfg.opacity = dark ? Math.max(0.16f, Math.min(0.48f, cfg.opacity * 0.85f))
                               : Math.max(0.45f, Math.min(0.88f, cfg.opacity + 0.35f));
            cfg.lightAngleDeg = mainLightAngle;
            cfg.lightXFrac = mainLightX;
            cfg.lightYFrac = mainLightY;
            LiquidGlassDrawable lgd = new LiquidGlassDrawable(cfg);
            mainLiquidDrawables.add(lgd);
            return lgd;
        }
        GradientDrawable d = new GradientDrawable();
        d.setColor(dark ? Color.parseColor("#2C2C2E") : Color.parseColor("#FFFFFF"));
        d.setStroke(dp(0.8f), dark ? Color.parseColor("#26FFFFFF") : Color.parseColor("#14000000"));
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private void updateMiniPreview() {
        boolean dark = prefs.isEffectiveDark(this);
        String tm = prefs.getThemeMode();
        boolean isIos272 = "ios272".equals(tm);
        boolean isIos273 = "ios273".equals(tm);
        int acc = getAccentInt();
        String gs = prefs.getGlassStyle();

        if (isIos272 || isIos273) {
            GradientDrawable tray = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    isIos272 ? new int[]{Color.parseColor("#E6E8ED"), Color.parseColor("#E0E2E8")}
                             : new int[]{Color.parseColor("#EAECEF"), Color.parseColor("#E3E6EB")});
            tray.setCornerRadius(dp(isIos273 ? 20 : 18));
            tray.setStroke(dp(0.9f), isIos273 ? Color.parseColor("#C7CAD3") : Color.parseColor("#D2D5DD"));
            previewMiniKeyboard.setBackground(tray);

            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setColor(Color.parseColor("#FFFFFFFF"));
            badgeBg.setCornerRadius(dp(11));
            tvMiniBadge.setBackground(badgeBg);
            tvMiniBadge.setTextColor(Color.parseColor("#111113"));

            TextView[] mks = {mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace, mkGo};
            float kr = dp(isIos273 ? 11f : 8.5f);
            for (TextView k : mks) {
                GradientDrawable kd = new GradientDrawable();
                kd.setColor(Color.WHITE);
                kd.setStroke(Math.max(1, dp(isIos273 ? 0.8f : 0.6f)), isIos273 ? Color.parseColor("#1C000000") : Color.parseColor("#14000000"));
                kd.setCornerRadius(kr);
                k.setBackground(kd);
                k.setTextColor(isIos272 ? Color.parseColor("#0D0D0F") : Color.parseColor("#1C1C1E"));
            }
            return;
        }

        // Custom photo background live preview if set
        if (prefs.hasCustomBg()) {
            java.io.File bgFile = KeyboardPrefs.getCustomBgFile(this);
            if (bgFile.exists()) {
                try {
                    android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeFile(bgFile.getAbsolutePath());
                    if (bmp != null) {
                        android.graphics.Bitmap rounded = buildRoundedPreviewBitmap(bmp, dp(18), prefs.getCustomBgDim(), dark);
                        bmp.recycle();
                        previewMiniKeyboard.setBackground(new android.graphics.drawable.BitmapDrawable(getResources(), rounded));
                        GradientDrawable badgeBg = new GradientDrawable();
                        badgeBg.setColor(Color.parseColor("#78000000"));
                        badgeBg.setCornerRadius(dp(11));
                        tvMiniBadge.setBackground(badgeBg);
                        tvMiniBadge.setTextColor(Color.WHITE);

                        TextView[] mks = {mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace};
                        int keyFill = dark ? Color.parseColor("#44FFFFFF") : Color.parseColor("#B8FFFFFF");
                        int keyStroke = "neon".equals(gs) ? acc : (dark ? Color.parseColor("#48FFFFFF") : Color.parseColor("#30000000"));
                        for (TextView k : mks) {
                            GradientDrawable kd = new GradientDrawable();
                            kd.setColor(keyFill);
                            kd.setStroke(dp(0.8f), keyStroke);
                            kd.setCornerRadius(dp(8));
                            k.setBackground(kd);
                            k.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
                        }
                        mkGo.setBackground(makeAccentPill(acc, 8f));
                        mkGo.setTextColor(Color.WHITE);
                        return;
                    }
                } catch (Throwable ignored) {}
            }
        }

        // Rich colorful rainbow/ambient liquid glass card backdrop (matching 2325.jpg!)
        GradientDrawable tray = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                dark ? new int[]{Color.parseColor("#1A3A5C"), Color.argb(220, Color.red(acc) / 2, Color.green(acc) / 2, Color.blue(acc) / 2), Color.parseColor("#2B1A42")}
                     : new int[]{Color.parseColor("#DCEBFF"), Color.parseColor("#F5E2FF"), Color.parseColor("#FFF0DC")});
        tray.setCornerRadius(dp(18));
        tray.setStroke(dp(1.0f), "neon".equals(gs) ? acc : (dark ? Color.parseColor("#44FFFFFF") : Color.parseColor("#AAFFFFFF")));
        previewMiniKeyboard.setBackground(tray);

        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(dark ? Color.parseColor("#66000000") : Color.parseColor("#AAFFFFFF"));
        badgeBg.setCornerRadius(dp(11));
        tvMiniBadge.setBackground(badgeBg);
        tvMiniBadge.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
        if (prefs.isLiquidGlassEnabled()) {
            tvMiniBadge.setText(prefs.isLgFrostedCompare()
                    ? "i keyboard • iOS 7 Frosted"
                    : ("i keyboard • Liquid Glass (" + prefs.getLgRefraction() + "px)"));
        } else {
            tvMiniBadge.setText("i keyboard • Classic Glass");
        }

        TextView[] mks = {mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace};
        if (prefs.isLiquidGlassEnabled()) {
            float d = getResources().getDisplayMetrics().density;
            for (TextView k : mks) {
                LiquidGlassDrawable.Config cfg = LiquidGlassDrawable.Config.fromPrefs(
                        prefs, dark, d, 9f, false, "thick".equals(prefs.getLgPreset()));
                k.setBackground(new LiquidGlassDrawable(cfg));
                k.setTextColor(dark ? Color.WHITE : Color.parseColor("#111827"));
            }
        } else {
            int keyFill = dark ? ("crystal".equals(gs) ? Color.parseColor("#28FFFFFF") : Color.parseColor("#3BFFFFFF"))
                               : Color.parseColor("#D8FFFFFF");
            int keyStroke = "neon".equals(gs) ? acc : (dark ? Color.parseColor("#38FFFFFF") : Color.parseColor("#24000000"));
            for (TextView k : mks) {
                GradientDrawable kd = new GradientDrawable();
                kd.setColor(keyFill);
                kd.setStroke(dp(0.8f), keyStroke);
                kd.setCornerRadius(dp(8));
                k.setBackground(kd);
                k.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
            }
        }
        mkGo.setBackground(makeAccentPill(acc, 8f));
        mkGo.setTextColor(Color.WHITE);
    }

    private void updateThemeAndColorUI(boolean dark) {
        mainLiquidDrawables.clear();
        int accent = getAccentInt();
        int bgColor = dark ? (isMainLiquidUiActive() ? Color.parseColor("#0B1020") : Color.parseColor("#000000"))
                           : (isMainLiquidUiActive() ? Color.parseColor("#DCEBFF") : Color.parseColor("#F2F2F7"));
        int textPrim = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int textSec = dark ? Color.parseColor("#8E8E93") : Color.parseColor("#6C6C70");

        mainRoot.setBackground(makeAmbientBackdrop(dark, accent));
        try {
            Window w = getWindow();
            w.setStatusBarColor(bgColor);
            w.setNavigationBarColor(bgColor);
            if (Build.VERSION.SDK_INT >= 23) {
                int flags = w.getDecorView().getSystemUiVisibility();
                flags = dark ? (flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                w.getDecorView().setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {}

        tvAppTitle.setTextColor(textPrim);
        tvSubPageTitle.setTextColor(textPrim);
        tvSubBack.setTextColor(accent);
        ivSubBackArrow.setColorFilter(accent);
        btnSubBack.setBackground(makeGlassPill(dark, 20f));

        // Language pill
        langSwitchPill.setBackground(makeSegmentTrack(dark));
        boolean en = "en".equals(prefs.getUiLanguage());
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
        groupCardKeyboard.setBackground(makeCardDrawable(dark, 22f));
        groupCardLook.setBackground(makeCardDrawable(dark, 22f));
        groupCardTools.setBackground(makeCardDrawable(dark, 22f));
        for (LinearLayout sc : subCards) sc.setBackground(makeCardDrawable(dark, 22f));

        for (FrameLayout ib : iconBgs) {
            GradientDrawable d = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    dark ? new int[]{Color.parseColor("#38FFFFFF"), Color.parseColor("#1AFFFFFF")}
                         : new int[]{Color.parseColor("#DDFFFFFF"), Color.parseColor("#A8E6EEFF")});
            d.setStroke(dp(0.8f), dark ? Color.parseColor("#42FFFFFF") : Color.parseColor("#FFFFFFFF"));
            d.setCornerRadius(dp(10));
            ib.setBackground(d);
        }
        for (ImageView iv : rowIcons) iv.setColorFilter(textPrim);
        for (ImageView ch : rowChevrons) ch.setColorFilter(textSec);

        TextView[] navTitles = {tvNavSetup, tvNavLayout, tvNavTyping, tvNavAppearance, tvNavLiquidGlass, tvNavFeedback, tvNavVoice, tvNavBackup,
                tvThemeModeTitle, tvGlassStyleTitle, tvColorPaletteTitle, tvCustomBgTitle, tvTouchFxTitle, tvLightLayerTitle,
                tvBlurTitle, tvTintTitle, tvSurfaceToneTitle,
                tvLayoutStyleTitle, tvFontTitle,
                tvSwNumberRow, tvSwTopBar, tvSwBottomBorders, tvSwColoredReturn, tvSwAutocorrect, tvSwSuggestions, tvSwSwipe, tvSwPopup, tvSwSound, tvSwHaptic};
        for (TextView tv : navTitles) if (tv != null) tv.setTextColor(textPrim);

        TextView[] secLabels = {tvGrpKeyboard, tvGrpLook, tvGrpTools, tvValSetup, tvValLayout, tvValTyping, tvValAppearance, tvValLiquidGlass,
                tvValFeedback, tvValVoice, tvValBackup, tvSubSecSetup, tvSubSecWritingLangs, tvSetupStatusDetail, tvPreviewHeader, tvThemeStyleHeader,
                tvGlassSurfaceHeader, tvGlassSurfaceMode, tvGlassLabel, tvTintVal, tvBrightnessTitle, tvBrightnessVal,
                tvCustomBgDimTitle, tvCustomBgDimVal,
                tvKeyHeightLabel, tvKeyWidthLabel, tvSizeLabel, tvFontSizeLabel, tvSoundVolumeLabel, tvHapticStrengthLabel, tvVoiceDesc, tvBackupTitle};
        for (TextView tv : secLabels) if (tv != null) tv.setTextColor(textSec);

        int divColor = dark ? Color.parseColor("#2C2C2E") : Color.parseColor("#E5E5EA");
        for (View dv : dividers) if (dv != null) dv.setBackgroundColor(divColor);

        // Segmented controls (exact 2325.jpg style!)
        segThemeTrack.setBackground(makeSegmentTrack(dark));
        if (segThemeIosTrack != null) segThemeIosTrack.setBackground(makeSegmentTrack(dark));
        segGlassTrack.setBackground(makeSegmentTrack(dark));
        segLayoutTrack.setBackground(makeSegmentTrack(dark));
        segFontTrack.setBackground(makeSegmentTrack(dark));
        segLightLayerTrack.setBackground(makeSegmentTrack(dark));

        String tm = prefs.getThemeMode();
        styleSegment(btnThemeAuto, "auto".equals(tm), dark, textPrim, textSec);
        styleSegment(btnThemeDark, "dark".equals(tm), dark, textPrim, textSec);
        styleSegment(btnThemeLight, "light".equals(tm), dark, textPrim, textSec);
        if (btnThemeIos272 != null) styleSegment(btnThemeIos272, "ios272".equals(tm), dark, textPrim, textSec);
        if (btnThemeIos273 != null) styleSegment(btnThemeIos273, "ios273".equals(tm), dark, textPrim, textSec);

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
        if (btnResetAllSettings != null) {
            GradientDrawable resetBg = new GradientDrawable();
            resetBg.setCornerRadius(dp(14));
            resetBg.setColor(dark ? Color.parseColor("#22FF453A") : Color.parseColor("#18FF3B30"));
            resetBg.setStroke(Math.max(1, dp(0.8f)), dark ? Color.parseColor("#55FF453A") : Color.parseColor("#44FF3B30"));
            btnResetAllSettings.setBackground(resetBg);
            btnResetAllSettings.setTextColor(dark ? Color.parseColor("#FF6961") : Color.parseColor("#D70015"));
        }
        etPinTest.setBackground(makeGlassPill(dark, 14f));
        etPinTest.setTextColor(textPrim);
        etPinTest.setHintTextColor(textSec);

        // Custom background controls styling
        boolean hasBg = prefs.hasCustomBg() && KeyboardPrefs.getCustomBgFile(this).exists();
        if (btnPickCustomBg != null) {
            btnPickCustomBg.setBackground(makeAccentPill(accent, 12f));
            btnPickCustomBg.setTextColor(Color.WHITE);
        }
        if (btnClearCustomBg != null) {
            btnClearCustomBg.setVisibility(hasBg ? View.VISIBLE : View.GONE);
            GradientDrawable clrBg = new GradientDrawable();
            clrBg.setCornerRadius(dp(12));
            clrBg.setColor(dark ? Color.parseColor("#24FF453A") : Color.parseColor("#18FF3B30"));
            clrBg.setStroke(Math.max(1, dp(0.8f)), dark ? Color.parseColor("#55FF453A") : Color.parseColor("#44FF3B30"));
            btnClearCustomBg.setBackground(clrBg);
            btnClearCustomBg.setTextColor(dark ? Color.parseColor("#FF6961") : Color.parseColor("#D70015"));
        }
        if (customBgDimRow != null) {
            customBgDimRow.setVisibility(hasBg ? View.VISIBLE : View.GONE);
        }

        // Touch effect horizontal pills
        String fx = prefs.getTouchEffect();
        Button[] fxBtns = {btnFxNone, btnFxBurst, btnFxColorPop, btnFxRipple, btnFxGlow, btnFxSparks, btnFxAurora, btnFxPlasma, btnFxPrism};
        String[] fxKeys = {"none", "burst", "colorpop", "ripple", "glow", "sparks", "aurora", "plasma", "prism"};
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

        if (btnResetGlassSurface != null) {
            GradientDrawable rb = new GradientDrawable();
            rb.setColor(dark ? Color.parseColor("#182C4A") : Color.parseColor("#E3F0FF"));
            rb.setCornerRadius(dp(16));
            btnResetGlassSurface.setBackground(rb);
            btnResetGlassSurface.setTextColor(Color.parseColor("#0A84FF"));
        }
        for (Button stepBtn : new Button[]{btnSurfaceToneMinus, btnSurfaceTonePlus}) {
            if (stepBtn != null) {
                GradientDrawable sb = new GradientDrawable();
                sb.setColor(dark ? Color.parseColor("#2C2C2E") : Color.parseColor("#E5E5EA"));
                sb.setCornerRadius(dp(10));
                stepBtn.setBackground(sb);
                stepBtn.setTextColor(textPrim);
            }
        }
        for (TextView lbl : writingLangLabels) lbl.setTextColor(textPrim);
        for (View dv : writingLangDividers) dv.setBackgroundColor(divColor);

        refreshAllSwitchVisuals(dark);
        updateSliderLabels();

        SeekBar[] allSeeks = {seekGlass, seekGlassTint, seekSurfaceBrightness, seekCustomBgDim, seekKeyHeight, seekKeyWidth, seekSize, seekFontSize, seekSoundVolume, seekHapticStrength};
        for (SeekBar sb : allSeeks) {
            if (sb != null) {
                sb.setProgressTintList(null);
                sb.setThumbTintList(null);
                sb.setProgressDrawable(getDrawable(dark ? R.drawable.bg_ios27_seek_progress_dark : R.drawable.bg_ios27_seek_progress_light));
                sb.setThumb(getDrawable(R.drawable.bg_ios27_seek_thumb));
                sb.setSplitTrack(false);
                sb.setPadding(dp(18), dp(6), dp(18), dp(6));
            }
        }

        buildLiquidGlassSettingsUI(dark);
        updateMiniPreview();
        updateHomeValueSummaries();
        updateMicButtonUI();
    }

    private interface MainIntConsumer { void accept(int v); }

    private void syncMainLiquidDrawablesLive(boolean dark) {
        int tint = LiquidGlassDrawable.Config.parseHexSafe(prefs.getLgTintHex(), Color.WHITE);
        boolean frosted = prefs.isLgFrostedCompare();
        float op = prefs.getLgOpacity() / 100f;
        float bl = prefs.getLgBlur();
        float ref = prefs.getLgRefraction();
        float ed = prefs.getLgEdge() / 100f;
        float sat = prefs.getLgSaturate() / 100f;
        float sh = prefs.getLgShadow() / 100f;
        for (int i = 0; i < lgDemoDrawables.size(); i++) {
            LiquidGlassDrawable.Config c = lgDemoDrawables.get(i).getConfig();
            c.opacity = op;
            c.blurPx = bl;
            c.refractionPx = ref;
            c.edge = ed;
            c.saturate = sat;
            c.shadow = sh;
            c.tintColor = tint;
            c.dark = dark;
            c.frostedCompare = frosted;
            lgDemoDrawables.get(i).invalidateSelf();
        }
        for (int i = 0; i < mainLiquidDrawables.size(); i++) {
            LiquidGlassDrawable.Config c = mainLiquidDrawables.get(i).getConfig();
            c.opacity = dark ? Math.max(0.14f, Math.min(0.45f, op * 0.72f))
                             : Math.max(0.42f, Math.min(0.86f, op + 0.32f));
            c.blurPx = bl;
            c.refractionPx = ref;
            c.edge = ed;
            c.saturate = sat;
            c.shadow = sh;
            c.tintColor = tint;
            c.dark = dark;
            c.frostedCompare = frosted;
            mainLiquidDrawables.get(i).invalidateSelf();
        }
        updateMiniPreview();
        updateHomeValueSummaries();
    }

    private void replayMainLiquidDemo() {
        if (lgDemoAnimator != null) lgDemoAnimator.cancel();
        lgDemoAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        lgDemoAnimator.setDuration(820);
        lgDemoAnimator.addUpdateListener(anim -> {
            float t = (Float) anim.getAnimatedValue();
            float f = 1f - (1f - t) * (1f - t) * (1f - t);
            for (int i = 0; i < lgDemoDrawables.size(); i++) {
                lgDemoDrawables.get(i).setAppearFactor(f);
            }
            for (int i = 0; i < mainLiquidDrawables.size(); i++) {
                mainLiquidDrawables.get(i).setAppearFactor(f);
            }
        });
        lgDemoAnimator.start();
    }

    private void attachMainTouchGlow(View v, LiquidGlassDrawable lgd) {
        v.setOnTouchListener((view, ev) -> {
            if (!prefs.isLgTouchGlow()) return false;
            int act = ev.getActionMasked();
            float fx = view.getWidth() > 0 ? Math.max(0f, Math.min(1f, ev.getX() / view.getWidth())) : 0.5f;
            float fy = view.getHeight() > 0 ? Math.max(0f, Math.min(1f, ev.getY() / view.getHeight())) : 0.5f;
            if (act == android.view.MotionEvent.ACTION_DOWN) {
                android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0.05f, 1f);
                va.setDuration(300);
                va.addUpdateListener(a -> lgd.setTouchRipple(fx, fy, (Float) a.getAnimatedValue()));
                va.start();
            } else if (act == android.view.MotionEvent.ACTION_UP || act == android.view.MotionEvent.ACTION_CANCEL) {
                android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(1f, 0f);
                va.setDuration(260);
                va.addUpdateListener(a -> lgd.setTouchRipple(fx, fy, (Float) a.getAnimatedValue()));
                va.start();
            }
            return false;
        });
    }

    private void addMainLgSlider(LinearLayout host, boolean dark, int textPrim, int textSec,
                                 String title, int min, int max, int val, String unit, MainIntConsumer onChange) {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(10);
        top.setLayoutParams(tlp);

        TextView tvT = new TextView(this);
        tvT.setText(title);
        tvT.setTextColor(textPrim);
        tvT.setTextSize(13f);
        tvT.setTypeface(null, android.graphics.Typeface.BOLD);
        tvT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(tvT);

        final TextView tvV = new TextView(this);
        tvV.setText(val + unit);
        tvV.setTextColor(textSec);
        tvV.setTextSize(12.5f);
        top.addView(tvV);
        host.addView(top);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, val - min)));
        sb.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        sb.setProgressTintList(null);
        sb.setThumbTintList(null);
        sb.setProgressDrawable(getDrawable(dark ? R.drawable.bg_ios27_seek_progress_dark : R.drawable.bg_ios27_seek_progress_light));
        sb.setThumb(getDrawable(R.drawable.bg_ios27_seek_thumb));
        sb.setSplitTrack(false);
        sb.setPadding(dp(18), dp(6), dp(18), dp(6));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                int v = min + p;
                tvV.setText(v + unit);
                if (fromUser) {
                    onChange.accept(v);
                    syncMainLiquidDrawablesLive(prefs.isEffectiveDark(MainActivity.this));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        host.addView(sb);
    }

    private void addMainLgSwitch(LinearLayout host, boolean dark, int textPrim, int divColor,
                                 String label, boolean checked, android.widget.CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        row.setClickable(true);
        row.setFocusable(true);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(textPrim);
        tv.setTextSize(13.5f);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        syncSwitchTrack(sw, checked, dark);
        sw.setOnCheckedChangeListener((b, c) -> {
            syncSwitchTrack((Switch) b, c, dark);
            listener.onCheckedChanged(b, c);
            updateThemeAndColorUI(prefs.isEffectiveDark(MainActivity.this));
        });
        row.setOnClickListener(v -> sw.toggle());
        row.addView(sw);
        host.addView(row);

        View div = new View(this);
        div.setBackgroundColor(divColor);
        div.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(0.6f)));
        host.addView(div);
    }

    private void buildLiquidGlassSettingsUI(boolean dark) {
        boolean en = "en".equals(prefs.getUiLanguage());
        int textPrim = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int textSec = dark ? Color.parseColor("#8E8E93") : Color.parseColor("#6C6C70");
        int divColor = dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#18000000");
        int accent = getAccentInt();
        float d = getResources().getDisplayMetrics().density;

        // Shortcut card inside pageAppearance -> jumps straight to dedicated Liquid Glass Mode page
        if (liquidGlassDynamicHost != null) {
            liquidGlassDynamicHost.removeAllViews();
            Button btnOpenStudio = new Button(this);
            btnOpenStudio.setAllCaps(false);
            btnOpenStudio.setStateListAnimator(null);
            btnOpenStudio.setText(en ? "✨ Open Liquid Glass Studio (Full Controls)" : "✨ باز کردن تنظیمات کامل حالت Liquid Glass");
            btnOpenStudio.setTextColor(Color.WHITE);
            btnOpenStudio.setTextSize(13f);
            btnOpenStudio.setBackground(makeAccentPill(accent, 14f));
            btnOpenStudio.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
            btnOpenStudio.setOnClickListener(v -> openSubPage(7));
            liquidGlassDynamicHost.addView(btnOpenStudio);
        }

        // 1. Live Interactive Liquid Glass Demo Card (matches HTML Sunset/Night stage!)
        lgDemoDrawables.clear();
        if (subCardLiquidGlassPreview != null) {
            subCardLiquidGlassPreview.removeAllViews();

            LinearLayout stage = new LinearLayout(this);
            stage.setOrientation(LinearLayout.VERTICAL);
            stage.setPadding(dp(14), dp(14), dp(14), dp(14));
            GradientDrawable stageBg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    dark ? new int[]{Color.parseColor("#1D2671"), Color.parseColor("#7B2CBF"), Color.parseColor("#0F172A")}
                         : new int[]{Color.parseColor("#7B2CBF"), Color.parseColor("#E11D48"), Color.parseColor("#FB923C")});
            stageBg.setCornerRadius(dp(18));
            stage.setBackground(stageBg);

            // Live Liquid Glass Lens Hero Pill inside stage
            LinearLayout heroPill = new LinearLayout(this);
            heroPill.setOrientation(LinearLayout.VERTICAL);
            heroPill.setGravity(android.view.Gravity.CENTER);
            heroPill.setPadding(dp(14), dp(12), dp(14), dp(12));
            heroPill.setClickable(true);
            LiquidGlassDrawable.Config hCfg = LiquidGlassDrawable.Config.fromPrefs(prefs, dark, d, 20f, false, "thick".equals(prefs.getLgPreset()));
            hCfg.lightAngleDeg = mainLightAngle;
            hCfg.lightXFrac = mainLightX;
            hCfg.lightYFrac = mainLightY;
            LiquidGlassDrawable heroLgd = new LiquidGlassDrawable(hCfg);
            lgDemoDrawables.add(heroLgd);
            heroPill.setBackground(heroLgd);
            attachMainTouchGlow(heroPill, heroLgd);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            hlp.bottomMargin = dp(10);
            heroPill.setLayoutParams(hlp);

            TextView tvHero = new TextView(this);
            tvHero.setText(prefs.isLgFrostedCompare()
                    ? (en ? "iOS 7 Frosted Glass Mode" : "حالت مقایسه شیشه مات iOS 7")
                    : (en ? "Liquid Glass • Lens & Conic Rim" : "Liquid Glass • شکست نور عدسی و لبه یکپارچه"));
            tvHero.setTextColor(Color.WHITE);
            tvHero.setTextSize(13.5f);
            tvHero.setTypeface(null, android.graphics.Typeface.BOLD);
            tvHero.setGravity(android.view.Gravity.CENTER);
            heroPill.addView(tvHero);

            TextView tvSub = new TextView(this);
            tvSub.setText(en ? "Tap here to feel touch glow & directional light" : "اینجا را لمس کنید تا درخشش داخلی و نور جهت‌دار را ببینید");
            tvSub.setTextColor(Color.parseColor("#DDFFFFFF"));
            tvSub.setTextSize(11f);
            tvSub.setGravity(android.view.Gravity.CENTER);
            heroPill.addView(tvSub);
            stage.addView(heroPill);

            // Sample keys + Action pills row (Compare iOS 7 + Replay Materialize)
            LinearLayout actionRow = new LinearLayout(this);
            actionRow.setOrientation(LinearLayout.HORIZONTAL);
            actionRow.setGravity(android.view.Gravity.CENTER);

            Button btnCmp = new Button(this);
            btnCmp.setAllCaps(false);
            btnCmp.setStateListAnimator(null);
            btnCmp.setText(prefs.isLgFrostedCompare()
                    ? (en ? "Back to Liquid Glass" : "برگشت به Liquid Glass")
                    : (en ? "Compare iOS 7" : "مقایسه با iOS 7"));
            btnCmp.setTextColor(Color.WHITE);
            btnCmp.setTextSize(12f);
            LiquidGlassDrawable cmpLgd = new LiquidGlassDrawable(LiquidGlassDrawable.Config.fromPrefs(prefs, dark, d, 18f, false, false));
            lgDemoDrawables.add(cmpLgd);
            btnCmp.setBackground(cmpLgd);
            attachMainTouchGlow(btnCmp, cmpLgd);
            LinearLayout.LayoutParams cmpLp = new LinearLayout.LayoutParams(0, dp(36), 1f);
            cmpLp.setMarginEnd(dp(8));
            btnCmp.setLayoutParams(cmpLp);
            btnCmp.setOnClickListener(v -> {
                prefs.setLgFrostedCompare(!prefs.isLgFrostedCompare());
                updateThemeAndColorUI(prefs.isEffectiveDark(MainActivity.this));
            });
            actionRow.addView(btnCmp);

            Button btnReplay = new Button(this);
            btnReplay.setAllCaps(false);
            btnReplay.setStateListAnimator(null);
            btnReplay.setText(en ? "✨ Replay Materialize" : "✨ بازپخش شکل‌گیری");
            btnReplay.setTextColor(Color.WHITE);
            btnReplay.setTextSize(12f);
            LiquidGlassDrawable repLgd = new LiquidGlassDrawable(LiquidGlassDrawable.Config.fromPrefs(prefs, dark, d, 18f, false, false));
            lgDemoDrawables.add(repLgd);
            btnReplay.setBackground(repLgd);
            attachMainTouchGlow(btnReplay, repLgd);
            btnReplay.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
            btnReplay.setOnClickListener(v -> replayMainLiquidDemo());
            actionRow.addView(btnReplay);

            stage.addView(actionRow);
            subCardLiquidGlassPreview.addView(stage);
        }

        // 2. Full Controls Card inside dedicated pageLiquidGlass
        if (subCardLiquidGlass == null) return;
        subCardLiquidGlass.removeAllViews();

        addMainLgSwitch(subCardLiquidGlass, dark, textPrim, divColor,
                en ? "Enable Liquid Glass Mode" : "فعال‌سازی حالت Liquid Glass",
                prefs.isLiquidGlassEnabled(), (b, c) -> prefs.setLiquidGlassEnabled(c));
        addMainLgSwitch(subCardLiquidGlass, dark, textPrim, divColor,
                en ? "Apply Liquid Glass to Main Settings UI" : "اعمال حالت Liquid Glass روی خود تنظیمات اصلی",
                prefs.isLgSettingsUiEnabled(), (b, c) -> prefs.setLgSettingsUiEnabled(c));
        addMainLgSwitch(subCardLiquidGlass, dark, textPrim, divColor,
                en ? "Compare with iOS 7 Frosted" : "مقایسه با شیشه مات iOS 7",
                prefs.isLgFrostedCompare(), (b, c) -> prefs.setLgFrostedCompare(c));
        addMainLgSwitch(subCardLiquidGlass, dark, textPrim, divColor,
                en ? "Touch Internal Glow Ripple" : "درخشش داخلی از زیر انگشت هنگام لمس",
                prefs.isLgTouchGlow(), (b, c) -> prefs.setLgTouchGlow(c));
        addMainLgSwitch(subCardLiquidGlass, dark, textPrim, divColor,
                en ? "Dynamic Directional Specular Light" : "نور جهت‌دار پویا با حرکت انگشت",
                prefs.isLgDynamicLight(), (b, c) -> prefs.setLgDynamicLight(c));

        // 4 Presets Segmented Row
        TextView tvP = new TextView(this);
        tvP.setText(en ? "Ready Presets" : "پریست‌های آماده");
        tvP.setTextColor(textPrim);
        tvP.setTextSize(13f);
        tvP.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(12);
        plp.bottomMargin = dp(6);
        tvP.setLayoutParams(plp);
        subCardLiquidGlass.addView(tvP);

        LinearLayout pTrack = new LinearLayout(this);
        pTrack.setOrientation(LinearLayout.HORIZONTAL);
        pTrack.setPadding(dp(3), dp(3), dp(3), dp(3));
        pTrack.setBackground(makeSegmentTrack(dark));
        pTrack.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38)));
        String curP = prefs.getLgPreset();
        String[] pKeys = {"clear", "balanced", "tinted", "thick"};
        String[] pLbls = {"Clear", "Balanced", "Tinted", "Thick"};
        for (int i = 0; i < pKeys.length; i++) {
            final String pk = pKeys[i];
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setStateListAnimator(null);
            b.setPadding(0, 0, 0, 0);
            b.setMinWidth(0);
            b.setText(pLbls[i]);
            b.setTextSize(11.5f);
            b.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            boolean sel = pk.equals(curP) && !prefs.isLgFrostedCompare();
            styleSegment(b, sel, dark, textPrim, textSec);
            b.setOnClickListener(v -> {
                prefs.applyLgPreset(pk);
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
            });
            pTrack.addView(b);
        }
        subCardLiquidGlass.addView(pTrack);

        // 6 Optical Sliders
        addMainLgSlider(subCardLiquidGlass, dark, textPrim, textSec,
                en ? "Opacity / Tint (Clear → Tinted)" : "شفافیت / غلظت (Clear → Tinted)",
                0, 90, prefs.getLgOpacity(), "%", v -> prefs.setLgOpacity(v));
        addMainLgSlider(subCardLiquidGlass, dark, textPrim, textSec,
                en ? "Backdrop Blur" : "تاری پس‌زمینه (Blur)",
                0, 32, prefs.getLgBlur(), "px", v -> prefs.setLgBlur(v));
        addMainLgSlider(subCardLiquidGlass, dark, textPrim, textSec,
                en ? "Lens Refraction (Lensing)" : "شکست نور عدسی (Lensing)",
                0, 70, prefs.getLgRefraction(), "px", v -> prefs.setLgRefraction(v));
        addMainLgSlider(subCardLiquidGlass, dark, textPrim, textSec,
                en ? "Continuous Specular Rim Glow" : "درخشش لبه یکپارچه (Rim)",
                0, 100, prefs.getLgEdge(), "%", v -> prefs.setLgEdge(v));
        addMainLgSlider(subCardLiquidGlass, dark, textPrim, textSec,
                en ? "Color Saturation" : "اشباع رنگ پشت شیشه (Saturate)",
                100, 240, prefs.getLgSaturate(), "%", v -> prefs.setLgSaturate(v));
        addMainLgSlider(subCardLiquidGlass, dark, textPrim, textSec,
                en ? "Shadow Depth" : "عمق سایه (Shadow)",
                0, 100, prefs.getLgShadow(), "%", v -> prefs.setLgShadow(v));

        // Tint Swatches + Reset
        TextView tvSw = new TextView(this);
        tvSw.setText(en ? "Glass Tint Color" : "رنگ ته‌مایه شیشه");
        tvSw.setTextColor(textPrim);
        tvSw.setTextSize(13f);
        tvSw.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(12);
        slp.bottomMargin = dp(8);
        tvSw.setLayoutParams(slp);
        subCardLiquidGlass.addView(tvSw);

        LinearLayout swRow = new LinearLayout(this);
        swRow.setOrientation(LinearLayout.HORIZONTAL);
        swRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        String[] swHexes = {"#FFFFFF", "#E0F2FE", "#FEF3C7", "#F3E8FF", "#0F172A", "#DCFCE7"};
        String curTint = prefs.getLgTintHex();
        for (final String hex : swHexes) {
            boolean sel = hex.equalsIgnoreCase(curTint);
            View dot = new View(this);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(Color.parseColor(hex));
            gd.setStroke(dp(sel ? 2.6f : 1.0f), sel ? accent : (dark ? Color.parseColor("#88FFFFFF") : Color.parseColor("#44000000")));
            dot.setBackground(gd);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(30), dp(30));
            dlp.setMarginEnd(dp(10));
            dot.setLayoutParams(dlp);
            dot.setOnClickListener(v -> {
                prefs.setLgTintHex(hex);
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
            });
            swRow.addView(dot);
        }
        subCardLiquidGlass.addView(swRow);

        Button btnResetLg = new Button(this);
        btnResetLg.setAllCaps(false);
        btnResetLg.setStateListAnimator(null);
        btnResetLg.setText(en ? "Reset Liquid Glass Defaults" : "بازنشانی تنظیمات Liquid Glass به پیش‌فرض");
        btnResetLg.setTextColor(accent);
        btnResetLg.setTextSize(13f);
        btnResetLg.setBackground(makeGlassPill(dark, 14f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        rlp.topMargin = dp(14);
        btnResetLg.setLayoutParams(rlp);
        btnResetLg.setOnClickListener(v -> {
            prefs.resetGlassSurfaceDefaults();
            updateThemeAndColorUI(prefs.isEffectiveDark(this));
        });
        subCardLiquidGlass.addView(btnResetLg);
    }

    private void syncSwitchTrack(Switch sw, boolean checked, boolean dark) {
        if (sw == null) return;
        sw.setThumbTintList(null);
        sw.setTrackTintList(null);
        sw.setThumbDrawable(getDrawable(R.drawable.bg_ios27_switch_thumb));
        GradientDrawable track = new GradientDrawable();
        track.setShape(GradientDrawable.RECTANGLE);
        track.setSize(dp(56), dp(28));
        track.setCornerRadius(dp(14));
        track.setColor(checked ? Color.parseColor("#FF34C759") : (dark ? Color.parseColor("#FF39393D") : Color.parseColor("#FFD1D1D6")));
        sw.setTrackDrawable(track);
        sw.setSwitchMinWidth(dp(56));
        sw.setShowText(false);
        sw.refreshDrawableState();
        sw.jumpDrawablesToCurrentState();
        sw.invalidate();
    }

    private void refreshAllSwitchVisuals(boolean dark) {
        Switch[] allSw = {switchNumberRow, switchTopBar, switchBottomBorders, switchColoredReturn, switchAutocorrect, switchSuggestions, switchSwipe, switchPopup, switchSound, switchHaptic};
        for (Switch sw : allSw) {
            if (sw != null) syncSwitchTrack(sw, sw.isChecked(), dark);
        }
        for (Switch sw : writingLangSwitches) {
            if (sw != null) syncSwitchTrack(sw, sw.isChecked(), dark);
        }
    }

    private void buildWritingLanguagesRows() {
        if (writingLangsContainer == null) return;
        writingLangsContainer.removeAllViews();
        writingLangSwitches.clear();
        writingLangLabels.clear();
        writingLangDividers.clear();
        boolean en = "en".equals(prefs.getUiLanguage());
        boolean dark = prefs.isEffectiveDark(this);
        int accent = getAccentInt();
        int primColor = dark ? Color.WHITE : Color.parseColor("#11131A");
        int subColor = dark ? Color.parseColor("#9AA2B5") : Color.parseColor("#6E7380");

        for (int i = 0; i < KeyboardPrefs.ALL_WRITING_LANGS.length; i++) {
            final String code = KeyboardPrefs.ALL_WRITING_LANGS[i];
            boolean builtIn = LanguagePackManager.isBuiltIn(code);
            boolean downloadable = LanguagePackManager.hasDownloadablePack(code);
            boolean downloaded = LanguagePackManager.isDownloaded(this, code);
            boolean downloading = LanguagePackManager.isDownloading(code);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(56));
            row.setPadding(0, dp(7), 0, dp(7));

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tv = new TextView(this);
            tv.setText(KeyboardLayouts.getLanguageDisplayName(code, en));
            tv.setTextSize(14f);
            tv.setTextColor(primColor);
            textCol.addView(tv);

            TextView tvSub = new TextView(this);
            tvSub.setTextSize(11f);
            if (builtIn) {
                tvSub.setText(en ? "Built-in smart prediction ✓" : "دیکشنری هوشمند داخلی ✓");
                tvSub.setTextColor(Color.parseColor("#30D158"));
            } else if (downloading) {
                tvSub.setText(en ? "Downloading smart pack..." : "در حال دانلود بسته هوشمند...");
                tvSub.setTextColor(accent);
            } else if (downloaded) {
                long kb = LanguagePackManager.getPackSizeKb(this, code);
                tvSub.setText(en ? ("Smart pack ready ✓ (" + kb + " KB)") : ("بسته هوشمند آماده ✓ (" + kb + " KB)"));
                tvSub.setTextColor(Color.parseColor("#30D158"));
            } else if (downloadable) {
                tvSub.setText(en ? "Layout ready • Smart pack downloadable" : "چیدمان آماده • دیکشنری قابل دانلود");
                tvSub.setTextColor(subColor);
            } else {
                tvSub.setText(en ? "Layout ready • Adaptive learning" : "چیدمان آماده • یادگیری شخصی");
                tvSub.setTextColor(subColor);
            }
            textCol.addView(tvSub);
            row.addView(textCol);

            // Download / Delete language pack button for downloadable languages
            if (downloadable) {
                Button btnPack = new Button(this);
                btnPack.setAllCaps(false);
                btnPack.setStateListAnimator(null);
                btnPack.setTextSize(11.5f);
                btnPack.setPadding(dp(10), 0, dp(10), 0);
                btnPack.setMinWidth(0);
                btnPack.setMinimumWidth(0);
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, dp(32));
                plp.leftMargin = dp(6);
                plp.rightMargin = dp(6);
                btnPack.setLayoutParams(plp);

                if (downloading) {
                    btnPack.setText("⏳");
                    btnPack.setEnabled(false);
                    btnPack.setBackground(makeGlassPill(dark, 11f));
                    btnPack.setTextColor(subColor);
                } else if (downloaded) {
                    btnPack.setText(en ? "Delete" : "حذف");
                    GradientDrawable delBg = new GradientDrawable();
                    delBg.setCornerRadius(dp(11));
                    delBg.setColor(dark ? Color.parseColor("#24FF453A") : Color.parseColor("#18FF3B30"));
                    btnPack.setBackground(delBg);
                    btnPack.setTextColor(dark ? Color.parseColor("#FF6961") : Color.parseColor("#D70015"));
                    btnPack.setOnClickListener(v -> {
                        LanguagePackManager.deletePack(this, code);
                        Toast.makeText(this, en ? "Language pack removed" : "بسته زبان حذف شد", Toast.LENGTH_SHORT).show();
                        buildWritingLanguagesRows();
                    });
                } else {
                    btnPack.setText(en ? "⬇ Get" : "⬇ دانلود");
                    btnPack.setBackground(makeAccentPill(accent, 11f));
                    btnPack.setTextColor(Color.WHITE);
                    btnPack.setOnClickListener(v -> {
                        LanguagePackManager.downloadPackAsync(this, code, (dlLang, ok, err) -> {
                            boolean isEn = "en".equals(prefs.getUiLanguage());
                            if (ok) {
                                Toast.makeText(this,
                                        isEn ? "Language pack downloaded ✓" : "بسته زبان با موفقیت دانلود شد ✓",
                                        Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(this,
                                        isEn ? ("Download failed: " + err) : ("خطا در دانلود بسته زبان (اینترنت را بررسی کنید)"),
                                        Toast.LENGTH_SHORT).show();
                            }
                            buildWritingLanguagesRows();
                        });
                        buildWritingLanguagesRows();
                    });
                }
                row.addView(btnPack);
            }

            Switch sw = new Switch(this);
            sw.setChecked(prefs.isLanguageEnabled(code));
            syncSwitchTrack(sw, sw.isChecked(), dark);
            sw.setOnCheckedChangeListener((b, c) -> {
                boolean ok = prefs.setLanguageEnabled(code, c);
                if (!ok) {
                    b.setChecked(true);
                    syncSwitchTrack((Switch) b, true, prefs.isEffectiveDark(this));
                    Toast.makeText(this, "en".equals(prefs.getUiLanguage()) ? "At least one language must stay enabled" : "حداقل یک زبان نوشتار باید فعال بماند", Toast.LENGTH_SHORT).show();
                } else {
                    syncSwitchTrack((Switch) b, c, prefs.isEffectiveDark(this));
                    if (c) WordEngine.ensureLanguageLoaded(this, code);
                }
            });

            textCol.setOnClickListener(v -> sw.toggle());
            row.addView(sw);
            writingLangsContainer.addView(row);
            writingLangLabels.add(tv);
            writingLangSwitches.add(sw);

            if (i < KeyboardPrefs.ALL_WRITING_LANGS.length - 1) {
                View div = new View(this);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.6f)));
                div.setLayoutParams(dlp);
                div.setBackgroundColor(dark ? Color.parseColor("#20FFFFFF") : Color.parseColor("#16000000"));
                writingLangsContainer.addView(div);
                writingLangDividers.add(div);
            }
        }
    }

    private void styleSegment(Button b, boolean active, boolean dark, int textPrim, int textSec) {
        b.setBackground(active ? makeSegmentActive(dark) : null);
        b.setTextColor(active ? Color.WHITE : textSec);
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

    private void launchCustomBgPicker() {
        boolean en = "en".equals(prefs.getUiLanguage());
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, REQ_PICK_CUSTOM_BG);
            return;
        } catch (Throwable ignored) {}

        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(Intent.createChooser(intent, en ? "Choose background photo" : "انتخاب تصویر پس‌زمینه"), REQ_PICK_CUSTOM_BG);
        } catch (Throwable t) {
            Toast.makeText(this, en ? "Could not open gallery" : "باز کردن گالری ناموفق بود", Toast.LENGTH_SHORT).show();
        }
    }

    private android.graphics.Bitmap decodeUriBitmapForCrop(android.net.Uri uri) {
        try {
            android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (java.io.InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                android.graphics.BitmapFactory.decodeStream(is, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            int maxDim = 1600;
            int sample = 1;
            int w = bounds.outWidth, h = bounds.outHeight;
            while (w / sample > maxDim || h / sample > maxDim) sample *= 2;

            android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
            opts.inSampleSize = sample;
            android.graphics.Bitmap decoded;
            try (java.io.InputStream is2 = getContentResolver().openInputStream(uri)) {
                if (is2 == null) return null;
                decoded = android.graphics.BitmapFactory.decodeStream(is2, null, opts);
            }
            if (decoded == null) return null;

            // Respect EXIF orientation so phone camera photos stay upright
            int rotDeg = 0;
            try (java.io.InputStream eis = getContentResolver().openInputStream(uri)) {
                if (eis != null && Build.VERSION.SDK_INT >= 24) {
                    android.media.ExifInterface exif = new android.media.ExifInterface(eis);
                    int ori = exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL);
                    if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_90) rotDeg = 90;
                    else if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_180) rotDeg = 180;
                    else if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_270) rotDeg = 270;
                }
            } catch (Throwable ignored) {}

            if (rotDeg != 0) {
                android.graphics.Matrix m = new android.graphics.Matrix();
                m.postRotate(rotDeg);
                android.graphics.Bitmap rotated = android.graphics.Bitmap.createBitmap(
                        decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), m, true);
                if (rotated != decoded) {
                    decoded.recycle();
                    decoded = rotated;
                }
            }
            return decoded;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void openCustomBgCropDialog(android.net.Uri uri) {
        boolean en = "en".equals(prefs.getUiLanguage());
        final android.graphics.Bitmap srcBmp = decodeUriBitmapForCrop(uri);
        if (srcBmp == null) {
            Toast.makeText(this, en ? "Could not load image" : "بارگذاری تصویر ناموفق بود", Toast.LENGTH_SHORT).show();
            return;
        }

        final android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0C0E14"));
        root.setPadding(dp(14), dp(20), dp(14), dp(18));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(en ? "Move & zoom to select keyboard area" : "عکس را جابه‌جا یا زوم کنید تا کادر کیبورد تنظیم شود");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(14f);
        tvTitle.setGravity(android.view.Gravity.CENTER);
        tvTitle.setPadding(dp(8), dp(6), dp(8), dp(12));
        root.addView(tvTitle);

        final BgCropView cropView = new BgCropView(this);
        cropView.setBitmap(srcBmp);
        LinearLayout.LayoutParams cvLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(cropView, cvLp);

        // Zoom slider row
        LinearLayout zoomRow = new LinearLayout(this);
        zoomRow.setOrientation(LinearLayout.HORIZONTAL);
        zoomRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        zoomRow.setPadding(dp(6), dp(10), dp(6), dp(12));

        TextView tvZoomLbl = new TextView(this);
        tvZoomLbl.setText(en ? "Zoom" : "بزرگ‌نمایی");
        tvZoomLbl.setTextColor(Color.parseColor("#AEAEB2"));
        tvZoomLbl.setTextSize(12.5f);
        zoomRow.addView(tvZoomLbl);

        final SeekBar zoomSeek = new SeekBar(this);
        zoomSeek.setMax(100);
        zoomSeek.setProgress(0);
        LinearLayout.LayoutParams zLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        zLp.leftMargin = dp(10);
        zoomSeek.setLayoutParams(zLp);
        final boolean[] updatingFromPinch = {false};
        zoomSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (fromUser && !updatingFromPinch[0]) {
                    cropView.setZoomProgress(p / 100f);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        cropView.setOnScaleChangeListener(p01 -> {
            updatingFromPinch[0] = true;
            zoomSeek.setProgress(Math.round(p01 * 100f));
            updatingFromPinch[0] = false;
        });
        zoomRow.addView(zoomSeek);
        root.addView(zoomRow);

        // Action buttons row
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(android.view.Gravity.CENTER_VERTICAL);

        Button btnCancel = new Button(this);
        btnCancel.setText(en ? "Cancel" : "انصراف");
        btnCancel.setAllCaps(false);
        btnCancel.setTextColor(Color.WHITE);
        btnCancel.setTextSize(14f);
        btnCancel.setBackground(makeGlassPill(true, 14f));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        clp.rightMargin = dp(8);
        btnCancel.setLayoutParams(clp);
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        Button btnApply = new Button(this);
        btnApply.setText(en ? "Apply Background ✓" : "تایید و اعمال پس‌زمینه ✓");
        btnApply.setAllCaps(false);
        btnApply.setTextColor(Color.WHITE);
        btnApply.setTextSize(14f);
        btnApply.setBackground(makeAccentPill(getAccentInt(), 14f));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, dp(44), 1.4f);
        btnApply.setLayoutParams(alp);
        btnApply.setOnClickListener(v -> {
            android.graphics.Bitmap cropped = cropView.exportCroppedBitmap(1280);
            if (cropped != null) {
                boolean saved = false;
                try {
                    java.io.File outFile = KeyboardPrefs.getCustomBgFile(this);
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile)) {
                        cropped.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, fos);
                        fos.flush();
                        saved = true;
                    }
                } catch (Throwable ignored) {
                } finally {
                    cropped.recycle();
                }
                if (saved) {
                    prefs.setHasCustomBg(true);
                    prefs.bumpCustomBgVersion();
                    updateThemeAndColorUI(prefs.isEffectiveDark(this));
                    Toast.makeText(this, en ? "Custom background applied ✓" : "تصویر پس‌زمینه با برش دلخواه تنظیم شد ✓", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, en ? "Could not save image" : "ذخیره تصویر ناموفق بود", Toast.LENGTH_SHORT).show();
                }
            }
            dialog.dismiss();
        });

        btnRow.addView(btnCancel);
        btnRow.addView(btnApply);
        root.addView(btnRow);

        dialog.setOnDismissListener(d -> {
            if (!srcBmp.isRecycled()) srcBmp.recycle();
        });
        dialog.setContentView(root);
        dialog.show();
    }

    private android.graphics.Bitmap buildRoundedPreviewBitmap(android.graphics.Bitmap src, int radiusPx, int dimPct, boolean dark) {
        int tw = 640, th = 260;
        android.graphics.Bitmap out = android.graphics.Bitmap.createBitmap(tw, th, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(out);
        android.graphics.Path path = new android.graphics.Path();
        android.graphics.RectF rect = new android.graphics.RectF(0, 0, tw, th);
        path.addRoundRect(rect, radiusPx, radiusPx, android.graphics.Path.Direction.CW);
        c.clipPath(path);

        float scale = Math.max((float) tw / src.getWidth(), (float) th / src.getHeight());
        float dx = (tw - src.getWidth() * scale) * 0.5f;
        float dy = (th - src.getHeight() * scale) * 0.5f;
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.postScale(scale, scale);
        m.postTranslate(dx, dy);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(src, m, p);

        int alpha = Math.round((dimPct / 100f) * 235f);
        if (alpha > 0) {
            c.drawColor(dark ? Color.argb(alpha, 6, 9, 16) : Color.argb(alpha, 245, 247, 252));
        }
        return out;
    }

    private void launchBackupPicker() {
        boolean en = "en".equals(prefs.getUiLanguage());
        String filename = "i-keyboard-backup.json";
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, filename);
            startActivityForResult(intent, REQ_BACKUP_SETTINGS);
            return;
        } catch (Throwable ignored) {}

        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/octet-stream");
            intent.putExtra(Intent.EXTRA_TITLE, filename);
            startActivityForResult(intent, REQ_BACKUP_SETTINGS);
            return;
        } catch (Throwable ignored) {}

        // Fallback for ROMs without DocumentsUI: save directly into Downloads via MediaStore (API 29+)
        if (saveBackupToDownloadsFallback(filename)) {
            Toast.makeText(this, en ? "Saved to Downloads/" + filename + " ✓" : "در پوشه Downloads ذخیره شد ✓", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, en ? "Could not open file picker" : "باز کردن انتخابگر فایل ناموفق بود", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean saveBackupToDownloadsFallback(String filename) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false;
        try {
            android.content.ContentValues cv = new android.content.ContentValues();
            cv.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename);
            cv.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/json");
            cv.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS);
            android.net.Uri uri = getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) return false;
            return writeBackupToUri(uri);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean writeBackupToUri(android.net.Uri uri) {
        java.io.OutputStream os = null;
        try {
            try {
                // "wt" truncates existing file on Android 10+ so overwriting never leaves trailing junk bytes
                os = getContentResolver().openOutputStream(uri, "wt");
            } catch (Throwable ignored) {}
            if (os == null) {
                try { os = getContentResolver().openOutputStream(uri, "w"); } catch (Throwable ignored) {}
            }
            if (os == null) {
                os = getContentResolver().openOutputStream(uri);
            }
            if (os == null) return false;
            String json = prefs.exportToJson(this);
            os.write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            os.flush();
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            try { if (os != null) os.close(); } catch (Throwable ignored) {}
        }
    }

    private void launchRestorePicker() {
        boolean en = "en".equals(prefs.getUiLanguage());
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, REQ_RESTORE_SETTINGS);
            return;
        } catch (Throwable ignored) {}

        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(Intent.createChooser(intent, en ? "Select backup JSON" : "انتخاب فایل پشتیبان"), REQ_RESTORE_SETTINGS);
        } catch (Throwable t) {
            Toast.makeText(this, en ? "Could not open file picker" : "باز کردن انتخابگر فایل ناموفق بود", Toast.LENGTH_SHORT).show();
        }
    }

    private void showResetAllDialog() {
        boolean en = "en".equals(prefs.getUiLanguage());
        new android.app.AlertDialog.Builder(this)
                .setTitle(en ? "Reset All Settings" : "بازنشانی همه تنظیمات")
                .setMessage(en
                        ? "Restore all keyboard settings to factory defaults? You can also clear your learned words."
                        : "آیا مطمئن هستید که می‌خواهید همه تنظیمات کیبورد به حالت پیش‌فرض کارخانه برگردد؟")
                .setPositiveButton(en ? "Reset Settings" : "فقط تنظیمات", (d, w) -> {
                    if (prefs.resetAllToDefaults(this, false)) {
                        Toast.makeText(this, en ? "Settings reset to defaults ✓" : "تنظیمات به پیش‌فرض بازنشانی شد ✓", Toast.LENGTH_SHORT).show();
                        recreate();
                    }
                })
                .setNeutralButton(en ? "Reset + Words" : "تنظیمات + کلمات", (d, w) -> {
                    if (prefs.resetAllToDefaults(this, true)) {
                        Toast.makeText(this, en ? "Settings & learned words reset ✓" : "تنظیمات و کلمات یادگرفته‌شده پاک شد ✓", Toast.LENGTH_SHORT).show();
                        recreate();
                    }
                })
                .setNegativeButton(en ? "Cancel" : "انصراف", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        android.net.Uri uri = data.getData();
        boolean en = "en".equals(prefs.getUiLanguage());
        if (requestCode == REQ_BACKUP_SETTINGS) {
            if (writeBackupToUri(uri)) {
                Toast.makeText(this, en ? "Settings backup saved ✓" : "پشتیبان تنظیمات ذخیره شد ✓", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, en ? "Backup failed" : "خطا در ذخیره پشتیبان", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_PICK_CUSTOM_BG) {
            openCustomBgCropDialog(uri);
        } else if (requestCode == REQ_RESTORE_SETTINGS) {
            try (java.io.InputStream is = getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                    String json = new String(bos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
                    if (prefs.importFromJson(this, json)) {
                        Toast.makeText(this, en ? "Settings restored ✓" : "تنظیمات با موفقیت بازیابی شد ✓", Toast.LENGTH_SHORT).show();
                        recreate();
                    } else {
                        Toast.makeText(this, en ? "Invalid backup file" : "فایل پشتیبان معتبر نیست", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, en ? "Could not read selected file" : "خواندن فایل انتخاب‌شده ناموفق بود", Toast.LENGTH_SHORT).show();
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
