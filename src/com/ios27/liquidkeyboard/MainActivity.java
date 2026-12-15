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

    private KeyboardPrefs prefs;
    private LinearLayout mainRoot;
    private ScrollView pageHome, subPageScroll;
    private LinearLayout subPageWrapper;
    private LinearLayout pageSetup, pageAppearance, pageLayout, pageTyping, pageFeedback, pageVoice, pageBackup;
    private LinearLayout[] subPages;
    private int currentSubPage = -1;

    private TextView tvAppTitle, btnUiFa, btnUiEn, tvSubPageTitle, tvSubBack;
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
    private LinearLayout segDesignTrack, segThemeTrack, segGlassTrack, segLayoutTrack, segFontTrack, segLightLayerTrack;
    private TextView tvMiniBadge, mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace, mkGo;
    private TextView tvSubSecSetup, tvSetupStatusDetail, tvPreviewHeader, tvThemeStyleHeader;
    private TextView tvDesignPresetTitle, tvThemeModeTitle, tvGlassStyleTitle, tvColorPaletteTitle, tvTouchFxTitle, tvLightLayerTitle, tvGlassLabel;
    private TextView tvLayoutStyleTitle, tvKeyHeightLabel, tvKeyWidthLabel, tvSizeLabel;
    private TextView tvFontTitle, tvFontSizeLabel, tvHapticStrengthLabel, tvVoiceDesc, tvBackupTitle;
    private TextView tvSwNumberRow, tvSwTopBar, tvSwBottomBorders, tvSwAutocorrect, tvSwSuggestions, tvSwSwipe, tvSwPopup, tvSwSound, tvSwHaptic;

    private Button btnEnable, btnSelect, btnMicPermission, btnBackupSettings, btnRestoreSettings;
    private Button btnDesignDefault, btnDesign272, btnDesign273, btnDesignDark;
    private Button btnThemeAuto, btnThemeDark, btnThemeLight;
    private Button btnGlassFrosted, btnGlassCrystal, btnGlassNeon, btnGlassSmoked;
    private Button btnLayoutIos, btnLayoutGboard, btnLayoutSamsung, btnLayoutSony;
    private Button btnFontSystem, btnFontIos;
    private Button btnFxNone, btnFxRipple, btnFxGlow, btnFxSparks, btnFxStarburst, btnFxRainbow, btnFxIce, btnFxShatter;
    private Button btnLayerOver, btnLayerUnder;

    private SeekBar seekGlass, seekKeyHeight, seekKeyWidth, seekSize, seekFontSize, seekHapticStrength;
    private Switch switchNumberRow, switchTopBar, switchBottomBorders, switchAutocorrect, switchSuggestions, switchSwipe, switchPopup, switchSound, switchHaptic;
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
        pageLayout = findViewById(R.id.pageLayout);
        pageTyping = findViewById(R.id.pageTyping);
        pageFeedback = findViewById(R.id.pageFeedback);
        pageVoice = findViewById(R.id.pageVoice);
        pageBackup = findViewById(R.id.pageBackup);
        subPages = new LinearLayout[]{pageSetup, pageLayout, pageTyping, pageAppearance, pageFeedback, pageVoice, pageBackup};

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
                findViewById(R.id.subCardLayout), findViewById(R.id.subCardTyping), findViewById(R.id.subCardFeedback),
                findViewById(R.id.subCardVoice), findViewById(R.id.subCardBackup)
        };
        previewCardOuter = findViewById(R.id.previewCardOuter);
        previewMiniKeyboard = findViewById(R.id.previewMiniKeyboard);
        tvMiniBadge = findViewById(R.id.tvMiniBadge);
        mk1 = findViewById(R.id.mk1); mk2 = findViewById(R.id.mk2); mk3 = findViewById(R.id.mk3); mk4 = findViewById(R.id.mk4);
        mk5 = findViewById(R.id.mk5); mk6 = findViewById(R.id.mk6); mk7 = findViewById(R.id.mk7); mk8 = findViewById(R.id.mk8);
        mk123 = findViewById(R.id.mk123); mkSpace = findViewById(R.id.mkSpace); mkGo = findViewById(R.id.mkGo);

        segDesignTrack = findViewById(R.id.segDesignTrack);
        segThemeTrack = findViewById(R.id.segThemeTrack);
        segGlassTrack = findViewById(R.id.segGlassTrack);
        segLayoutTrack = findViewById(R.id.segLayoutTrack);
        segFontTrack = findViewById(R.id.segFontTrack);
        segLightLayerTrack = findViewById(R.id.segLightLayerTrack);

        tvSubSecSetup = findViewById(R.id.tvSubSecSetup);
        tvSetupStatusDetail = findViewById(R.id.tvSetupStatusDetail);
        tvPreviewHeader = findViewById(R.id.tvPreviewHeader);
        tvThemeStyleHeader = findViewById(R.id.tvThemeStyleHeader);
        tvDesignPresetTitle = findViewById(R.id.tvDesignPresetTitle);
        tvThemeModeTitle = findViewById(R.id.tvThemeModeTitle);
        tvGlassStyleTitle = findViewById(R.id.tvGlassStyleTitle);
        tvColorPaletteTitle = findViewById(R.id.tvColorPaletteTitle);
        tvTouchFxTitle = findViewById(R.id.tvTouchFxTitle);
        tvLightLayerTitle = findViewById(R.id.tvLightLayerTitle);
        tvGlassLabel = findViewById(R.id.tvGlassLabel);
        tvLayoutStyleTitle = findViewById(R.id.tvLayoutStyleTitle);
        tvKeyHeightLabel = findViewById(R.id.tvKeyHeightLabel);
        tvKeyWidthLabel = findViewById(R.id.tvKeyWidthLabel);
        tvSizeLabel = findViewById(R.id.tvSizeLabel);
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
        btnDesignDefault = findViewById(R.id.btnDesignDefault);
        btnDesign272 = findViewById(R.id.btnDesign272);
        btnDesign273 = findViewById(R.id.btnDesign273);
        btnDesignDark = findViewById(R.id.btnDesignDark);
        btnThemeAuto = findViewById(R.id.btnThemeAuto);
        btnThemeDark = findViewById(R.id.btnThemeDark);
        btnThemeLight = findViewById(R.id.btnThemeLight);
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
        seekKeyHeight = findViewById(R.id.seekKeyHeight);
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
                findViewById(R.id.divAp0), findViewById(R.id.divAp1), findViewById(R.id.divAp2), findViewById(R.id.divAp3), findViewById(R.id.divAp4),
                findViewById(R.id.divL1), findViewById(R.id.divL2), findViewById(R.id.divL3), findViewById(R.id.divL4),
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
                "appearance theme dark light glass color blur effect ice shatter rainbow neon ios 27.2 27.3 design mode ظاهر تم شیشه رنگ جلوه نوری یخ شکستن حالت طراحی",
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

        btnDesignDefault.setOnClickListener(v -> { prefs.setKeyboardDesign("default"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnDesign272.setOnClickListener(v -> { prefs.setKeyboardDesign("ios27_2"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnDesign273.setOnClickListener(v -> { prefs.setKeyboardDesign("ios27_3"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnDesignDark.setOnClickListener(v -> { prefs.setKeyboardDesign("ios27_dark"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        btnThemeAuto.setOnClickListener(v -> { prefs.setThemeMode("auto"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnThemeDark.setOnClickListener(v -> { prefs.setThemeMode("dark"); prefs.setDark(true); updateThemeAndColorUI(true); });
        btnThemeLight.setOnClickListener(v -> { prefs.setThemeMode("light"); prefs.setDark(false); updateThemeAndColorUI(false); });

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
        seekKeyHeight.setProgress(Math.max(0, Math.min(65, prefs.getKeyHeight() - 75)));
        seekKeyWidth.setProgress(Math.max(0, Math.min(60, prefs.getKeyWidth() - 70)));
        seekSize.setProgress(Math.max(0, Math.min(50, prefs.getKeyboardSize() - 85)));
        seekFontSize.setProgress(Math.max(0, Math.min(65, prefs.getFontSize() - 80)));
        seekHapticStrength.setProgress(Math.max(0, Math.min(90, prefs.getHapticStrength() - 10)));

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
        tvNavFeedback.setText(en ? "Sound & Haptics" : "صدا و لرزش");
        tvNavVoice.setText(en ? "Voice Typing" : "تایپ صوتی");
        tvNavBackup.setText(en ? "Backup & Restore" : "پشتیبان‌گیری و بازیابی");

        tvSubSecSetup.setText(en ? "KEYBOARD ACTIVATION" : "فعال‌سازی کیبورد");
        btnEnable.setText(en ? "1. Enable" : "۱. فعال‌سازی");
        btnSelect.setText(en ? "2. Select" : "۲. انتخاب کیبورد");

        tvPreviewHeader.setText(en ? "PREVIEW" : "پیش‌نمایش");
        tvThemeStyleHeader.setText(en ? "THEME & STYLE" : "تم و سبک");
        tvDesignPresetTitle.setText(en ? "Keyboard Design Mode (4 Styles)" : "حالت طراحی کیبورد (۴ حالت)");
        btnDesignDefault.setText(en ? "Default" : "اصلی");
        btnDesign272.setText("iOS 27.2");
        btnDesign273.setText("iOS 27.3");
        btnDesignDark.setText("27 Dark");
        tvThemeModeTitle.setText(en ? "Keyboard Theme" : "تم کیبورد");
        btnThemeAuto.setText(en ? "System Auto" : "خودکار سیستم");
        btnThemeDark.setText(en ? "Dark" : "تیره");
        btnThemeLight.setText(en ? "Light" : "روشن");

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
        btnLayoutIos.setText("iOS 27");
        btnLayoutGboard.setText(en ? "Gboard" : "جی‌بورد");
        btnLayoutSamsung.setText(en ? "Samsung" : "سامسونگ");
        btnLayoutSony.setText(en ? "Sony" : "سونی");

        tvSwNumberRow.setText(en ? "Number row on top" : "ردیف اعداد در بالای کیبورد");
        tvSwTopBar.setText(en ? "Top toolbar (Settings, Mic, Paste)" : "نوار ابزار بالا (تنظیمات، میکروفون، پیست)");
        tvSwBottomBorders.setText(en ? "Glass borders on bottom row keys" : "حاشیه شیشه‌ای برای کلیدهای ردیف پایین");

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
        tvGlassLabel.setText((en ? "Glass & blur intensity: " : "شدت شیشه‌ای و بلور: ") + prefs.getGlassIntensity() + "%");
        tvKeyHeightLabel.setText((en ? "Vertical key size: " : "اندازه عمودی کلیدها: ") + prefs.getKeyHeight() + "%");
        tvKeyWidthLabel.setText((en ? "Horizontal key size: " : "اندازه افقی کلیدها: ") + prefs.getKeyWidth() + "%");
        tvSizeLabel.setText((en ? "Overall keyboard size: " : "اندازه کلی کیبورد: ") + prefs.getKeyboardSize() + "%");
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

        String kd = prefs.getKeyboardDesign();
        if ("ios27_2".equals(kd)) tvValAppearance.setText("iOS 27.2");
        else if ("ios27_3".equals(kd)) tvValAppearance.setText("iOS 27.3");
        else if ("ios27_dark".equals(kd)) tvValAppearance.setText("iOS 27 Dark");
        else {
            String gs = prefs.getGlassStyle();
            if ("crystal".equals(gs)) tvValAppearance.setText(en ? "Crystal" : "کریستال");
            else if ("neon".equals(gs)) tvValAppearance.setText(en ? "Neon" : "نئون");
            else if ("smoked".equals(gs)) tvValAppearance.setText(en ? "Smoked" : "دودی");
            else tvValAppearance.setText(en ? "Liquid Glass" : "شیشه مایع");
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

    private GradientDrawable makeAmbientBackdrop(boolean dark, int accent) {
        int r = Color.red(accent), g = Color.green(accent), b = Color.blue(accent);
        int[] cols = dark
                ? new int[]{
                        Color.rgb(Math.min(32, 10 + r / 10), Math.min(36, 12 + g / 10), Math.min(48, 18 + b / 8)),
                        Color.parseColor("#080A0F"),
                        Color.rgb(Math.min(28, 10 + b / 12), Math.min(24, 9 + r / 12), Math.min(38, 14 + g / 10))
                }
                : new int[]{
                        Color.parseColor("#E6EBF5"),
                        Color.parseColor("#ECEFF7"),
                        Color.parseColor("#E4E8F3")
                };
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, cols);
    }

    private GradientDrawable makeCardDrawable(boolean dark, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#2C242B3A"), Color.parseColor("#1E171D29")}
                     : new int[]{Color.parseColor("#EDFFFFFF"), Color.parseColor("#E2F8FAFF")});
        d.setStroke(dp(1.0f), dark ? Color.parseColor("#34FFFFFF") : Color.parseColor("#FFFFFFFF"));
        d.setCornerRadius(dp(Math.max(24f, radiusDp)));
        return d;
    }

    private GradientDrawable makeSegmentTrack(boolean dark) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#30141822"), Color.parseColor("#420E121B")}
                     : new int[]{Color.parseColor("#18000000"), Color.parseColor("#12000000")});
        d.setStroke(dp(0.8f), dark ? Color.parseColor("#28FFFFFF") : Color.parseColor("#33FFFFFF"));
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

    private GradientDrawable makeGlassPill(boolean dark, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#38FFFFFF"), Color.parseColor("#18FFFFFF")}
                     : new int[]{Color.parseColor("#D8FFFFFF"), Color.parseColor("#A8EEF3FF")});
        d.setStroke(dp(1.0f), dark ? Color.parseColor("#4CFFFFFF") : Color.parseColor("#F0FFFFFF"));
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private void updateMiniPreview() {
        String kd = prefs.getKeyboardDesign();
        boolean dark = prefs.isEffectiveDark(this);
        int acc = getAccentInt();
        String gs = prefs.getGlassStyle();
        TextView[] mks = {mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace};

        if ("ios27_2".equals(kd) || "ios27_3".equals(kd)) {
            boolean is273 = "ios27_3".equals(kd);
            GradientDrawable tray = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    is273 ? new int[]{Color.parseColor("#E3E6EC"), Color.parseColor("#D9DDE6")}
                          : new int[]{Color.parseColor("#ECEFF3"), Color.parseColor("#E4E7EC")});
            tray.setCornerRadius(dp(18));
            tray.setStroke(dp(1.0f), Color.parseColor("#F0FFFFFF"));
            previewMiniKeyboard.setBackground(tray);

            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setColor(Color.parseColor("#CCFFFFFF"));
            badgeBg.setCornerRadius(dp(11));
            tvMiniBadge.setBackground(badgeBg);
            tvMiniBadge.setText(is273 ? "i keyboard • iOS 27.3" : "i keyboard • iOS 27.2");
            tvMiniBadge.setTextColor(Color.parseColor("#111113"));

            for (TextView k : mks) {
                if (is273) {
                    GradientDrawable shadow = new GradientDrawable();
                    shadow.setColor(Color.parseColor("#32000000"));
                    shadow.setCornerRadius(dp(8));
                    GradientDrawable face = new GradientDrawable();
                    face.setColor(Color.WHITE);
                    face.setStroke(dp(0.7f), Color.parseColor("#1A000000"));
                    face.setCornerRadius(dp(8));
                    android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{shadow, face});
                    ld.setLayerInset(1, 0, 0, 0, dp(1.3f));
                    k.setBackground(ld);
                } else {
                    GradientDrawable kdBg = new GradientDrawable();
                    kdBg.setColor(Color.WHITE);
                    kdBg.setStroke(dp(0.7f), Color.parseColor("#14000000"));
                    kdBg.setCornerRadius(dp(9));
                    k.setBackground(kdBg);
                }
                k.setTextColor(Color.parseColor("#111113"));
            }
            GradientDrawable goBg = new GradientDrawable();
            goBg.setColor(Color.WHITE);
            goBg.setStroke(dp(0.8f), is273 ? Color.parseColor("#2A000000") : Color.parseColor("#14000000"));
            goBg.setCornerRadius(dp(8.5f));
            mkGo.setBackground(goBg);
            mkGo.setTextColor(Color.parseColor("#111113"));
            return;
        }

        if ("ios27_dark".equals(kd)) {
            GradientDrawable tray = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.parseColor("#1D2234"), Color.parseColor("#182A24"), Color.parseColor("#171922")});
            tray.setCornerRadius(dp(18));
            tray.setStroke(dp(1.1f), Color.parseColor("#4CFFFFFF"));
            previewMiniKeyboard.setBackground(tray);

            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setColor(Color.parseColor("#55000000"));
            badgeBg.setCornerRadius(dp(11));
            tvMiniBadge.setBackground(badgeBg);
            tvMiniBadge.setText("i keyboard • iOS 27 Dark");
            tvMiniBadge.setTextColor(Color.WHITE);

            for (TextView k : mks) {
                GradientDrawable kdBg = new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{Color.parseColor("#44FFFFFF"), Color.parseColor("#2AFFFFFF")});
                kdBg.setStroke(dp(0.85f), Color.parseColor("#52FFFFFF"));
                kdBg.setCornerRadius(dp(9));
                k.setBackground(kdBg);
                k.setTextColor(Color.WHITE);
            }
            GradientDrawable goBg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{Color.parseColor("#1E96FF"), Color.parseColor("#0A84FF")});
            goBg.setStroke(dp(0.8f), Color.parseColor("#66FFFFFF"));
            goBg.setCornerRadius(dp(9));
            mkGo.setBackground(goBg);
            mkGo.setTextColor(Color.WHITE);
            return;
        }

        // Default v41 preview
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
        tvMiniBadge.setText("i keyboard • Liquid Glass");
        tvMiniBadge.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));

        int keyFill = dark ? ("crystal".equals(gs) ? Color.parseColor("#28FFFFFF") : Color.parseColor("#3BFFFFFF"))
                           : Color.parseColor("#D8FFFFFF");
        int keyStroke = "neon".equals(gs) ? acc : (dark ? Color.parseColor("#38FFFFFF") : Color.parseColor("#24000000"));
        for (TextView k : mks) {
            GradientDrawable kdBg = new GradientDrawable();
            kdBg.setColor(keyFill);
            kdBg.setStroke(dp(0.8f), keyStroke);
            kdBg.setCornerRadius(dp(8));
            k.setBackground(kdBg);
            k.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
        }
        mkGo.setBackground(makeAccentPill(acc, 8f));
        mkGo.setTextColor(Color.WHITE);
    }

    private void updateThemeAndColorUI(boolean dark) {
        int accent = getAccentInt();
        int bgColor = dark ? Color.parseColor("#080A0F") : Color.parseColor("#E8ECF5");
        int textPrim = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int textSec = dark ? Color.parseColor("#8E94A4") : Color.parseColor("#5C6272");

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

        TextView[] navTitles = {tvNavSetup, tvNavLayout, tvNavTyping, tvNavAppearance, tvNavFeedback, tvNavVoice, tvNavBackup,
                tvDesignPresetTitle, tvThemeModeTitle, tvGlassStyleTitle, tvColorPaletteTitle, tvTouchFxTitle, tvLightLayerTitle, tvLayoutStyleTitle, tvFontTitle,
                tvSwNumberRow, tvSwTopBar, tvSwBottomBorders, tvSwAutocorrect, tvSwSuggestions, tvSwSwipe, tvSwPopup, tvSwSound, tvSwHaptic};
        for (TextView tv : navTitles) tv.setTextColor(textPrim);

        TextView[] secLabels = {tvGrpKeyboard, tvGrpLook, tvGrpTools, tvValSetup, tvValLayout, tvValTyping, tvValAppearance,
                tvValFeedback, tvValVoice, tvValBackup, tvSubSecSetup, tvSetupStatusDetail, tvPreviewHeader, tvThemeStyleHeader,
                tvGlassLabel, tvKeyHeightLabel, tvKeyWidthLabel, tvSizeLabel, tvFontSizeLabel, tvHapticStrengthLabel, tvVoiceDesc, tvBackupTitle};
        for (TextView tv : secLabels) tv.setTextColor(textSec);

        int divColor = dark ? Color.parseColor("#20FFFFFF") : Color.parseColor("#18000000");
        for (View dv : dividers) if (dv != null) dv.setBackgroundColor(divColor);

        // Segmented controls (exact 2325.jpg style!)
        segDesignTrack.setBackground(makeSegmentTrack(dark));
        segThemeTrack.setBackground(makeSegmentTrack(dark));
        segGlassTrack.setBackground(makeSegmentTrack(dark));
        segLayoutTrack.setBackground(makeSegmentTrack(dark));
        segFontTrack.setBackground(makeSegmentTrack(dark));
        segLightLayerTrack.setBackground(makeSegmentTrack(dark));

        String kd = prefs.getKeyboardDesign();
        styleSegment(btnDesignDefault, !"ios27_2".equals(kd) && !"ios27_3".equals(kd) && !"ios27_dark".equals(kd), dark, textPrim, textSec);
        styleSegment(btnDesign272, "ios27_2".equals(kd), dark, textPrim, textSec);
        styleSegment(btnDesign273, "ios27_3".equals(kd), dark, textPrim, textSec);
        styleSegment(btnDesignDark, "ios27_dark".equals(kd), dark, textPrim, textSec);

        String tm = prefs.getThemeMode();
        styleSegment(btnThemeAuto, "auto".equals(tm), dark, textPrim, textSec);
        styleSegment(btnThemeDark, "dark".equals(tm), dark, textPrim, textSec);
        styleSegment(btnThemeLight, "light".equals(tm), dark, textPrim, textSec);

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
        int iosGreen = Color.parseColor("#34C759");
        android.content.res.ColorStateList trackTint = new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{iosGreen, dark ? Color.parseColor("#38FFFFFF") : Color.parseColor("#2E000000")});
        android.content.res.ColorStateList thumbTint = new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.WHITE, Color.WHITE});
        Switch[] allSw = {switchNumberRow, switchTopBar, switchBottomBorders, switchAutocorrect, switchSuggestions, switchSwipe, switchPopup, switchSound, switchHaptic};
        for (Switch sw : allSw) {
            if (sw != null) {
                sw.setTrackTintList(trackTint);
                sw.setThumbTintList(thumbTint);
            }
        }
        android.content.res.ColorStateList blueCsl = android.content.res.ColorStateList.valueOf(activeBlue);
        SeekBar[] allSeeks = {seekGlass, seekKeyHeight, seekKeyWidth, seekSize, seekFontSize, seekHapticStrength};
        for (SeekBar sb : allSeeks) {
            if (sb != null) {
                sb.setProgressTintList(blueCsl);
                sb.setThumbTintList(blueCsl);
            }
        }

        updateMiniPreview();
        updateHomeValueSummaries();
        updateMicButtonUI();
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
