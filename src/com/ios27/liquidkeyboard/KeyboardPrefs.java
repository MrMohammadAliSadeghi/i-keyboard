package com.ios27.liquidkeyboard;

import android.content.Context;
import android.content.SharedPreferences;

public class KeyboardPrefs {
    private final SharedPreferences prefs;

    public KeyboardPrefs(Context context) {
        prefs = context.getSharedPreferences("ios27_keyboard_prefs", Context.MODE_PRIVATE);
    }

    public String getThemeMode() { return prefs.getString("theme_mode", "auto"); }
    public void setThemeMode(String v) { prefs.edit().putString("theme_mode", v).apply(); }

    private static volatile Boolean appDarkOverride = null;
    public static void setAppDarkOverride(Boolean dark) { appDarkOverride = dark; }

    public boolean isEffectiveDark(Context ctx) {
        String mode = getThemeMode();
        if ("dark".equals(mode)) return true;
        if ("light".equals(mode) || "ios272".equals(mode) || "ios273".equals(mode)) return false;
        if (appDarkOverride != null && ctx instanceof android.inputmethodservice.InputMethodService) return appDarkOverride;
        int nightMask = ctx.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return nightMask == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    public boolean isIos27WhiteTheme() { String m = getThemeMode(); return "ios272".equals(m) || "ios273".equals(m); }
    public String getColorTheme() { return prefs.getString("color_theme", "default"); }
    public void setColorTheme(String v) { prefs.edit().putString("color_theme", v).apply(); }

    public boolean isAutocorrectEnabled() { return prefs.getBoolean("autocorrect_enabled", true); }
    public void setAutocorrectEnabled(boolean v) { prefs.edit().putBoolean("autocorrect_enabled", v).apply(); }

    public boolean isDark() { return prefs.getBoolean("dark_mode", true); }
    public void setDark(boolean v) { prefs.edit().putBoolean("dark_mode", v).apply(); }

    public boolean isNumberRowEnabled() { return prefs.getBoolean("number_row", true); }
    public void setNumberRowEnabled(boolean v) { prefs.edit().putBoolean("number_row", v).apply(); }

    public boolean isPopupEnabled() { return prefs.getBoolean("popup_enabled", true); }
    public void setPopupEnabled(boolean v) { prefs.edit().putBoolean("popup_enabled", v).apply(); }

    public boolean isSoundEnabled() { return prefs.getBoolean("sound_enabled", true); }
    public void setSoundEnabled(boolean v) { prefs.edit().putBoolean("sound_enabled", v).apply(); }

    public boolean isHapticEnabled() { return prefs.getBoolean("haptic_enabled", true); }
    public void setHapticEnabled(boolean v) { prefs.edit().putBoolean("haptic_enabled", v).apply(); }

    public int getGlassIntensity() { return prefs.getInt("glass_intensity", 78); }
    public void setGlassIntensity(int v) {
        int clamped = Math.max(0, Math.min(100, v));
        prefs.edit().putInt("glass_intensity", clamped).putInt("blur_amount", clamped).apply();
    }

    public int getBlurAmount() { return prefs.getInt("blur_amount", getGlassIntensity()); }
    public void setBlurAmount(int v) { setGlassIntensity(v); }

    public int getGlassTint() { return prefs.getInt("glass_tint", 50); }
    public void setGlassTint(int v) {
        prefs.edit().putInt("glass_tint", Math.max(0, Math.min(100, v))).apply();
    }

    public int getSurfaceBrightness() { return prefs.getInt("surface_brightness", 50); }
    public void setSurfaceBrightness(int v) {
        prefs.edit().putInt("surface_brightness", Math.max(0, Math.min(100, v))).apply();
    }

    public void resetGlassSurfaceDefaults() {
        prefs.edit()
            .putInt("glass_intensity", 78)
            .putInt("blur_amount", 78)
            .putInt("glass_tint", 50)
            .putInt("surface_brightness", 50)
            .putBoolean("lg_enabled", true)
            .putInt("lg_opacity", 22)
            .putInt("lg_blur", 6)
            .putInt("lg_refraction", 34)
            .putInt("lg_edge", 85)
            .putInt("lg_saturate", 165)
            .putInt("lg_shadow", 45)
            .putString("lg_tint_hex", "#FFFFFF")
            .putString("lg_preset", "clear")
            .putBoolean("lg_frosted_compare", false)
            .putBoolean("lg_touch_glow", true)
            .putBoolean("lg_dynamic_light", true)
            .putBoolean("lg_settings_ui", true)
            .apply();
    }

    // === Liquid Glass Optical Engine Settings (mirrors full HTML/CSS/SVG physics) ===
    public boolean isLiquidGlassEnabled() { return prefs.getBoolean("lg_enabled", true); }
    public void setLiquidGlassEnabled(boolean v) { prefs.edit().putBoolean("lg_enabled", v).apply(); }

    public int getLgOpacity() { return prefs.getInt("lg_opacity", 22); }
    public void setLgOpacity(int v) { prefs.edit().putInt("lg_opacity", Math.max(0, Math.min(90, v))).putString("lg_preset", "custom").apply(); }

    public int getLgBlur() { return prefs.getInt("lg_blur", 6); }
    public void setLgBlur(int v) { prefs.edit().putInt("lg_blur", Math.max(0, Math.min(32, v))).putString("lg_preset", "custom").apply(); }

    public int getLgRefraction() { return prefs.getInt("lg_refraction", 34); }
    public void setLgRefraction(int v) { prefs.edit().putInt("lg_refraction", Math.max(0, Math.min(70, v))).putString("lg_preset", "custom").apply(); }

    public int getLgEdge() { return prefs.getInt("lg_edge", 85); }
    public void setLgEdge(int v) { prefs.edit().putInt("lg_edge", Math.max(0, Math.min(100, v))).putString("lg_preset", "custom").apply(); }

    public int getLgSaturate() { return prefs.getInt("lg_saturate", 165); }
    public void setLgSaturate(int v) { prefs.edit().putInt("lg_saturate", Math.max(100, Math.min(240, v))).putString("lg_preset", "custom").apply(); }

    public int getLgShadow() { return prefs.getInt("lg_shadow", 45); }
    public void setLgShadow(int v) { prefs.edit().putInt("lg_shadow", Math.max(0, Math.min(100, v))).putString("lg_preset", "custom").apply(); }

    public String getLgTintHex() { return prefs.getString("lg_tint_hex", "#FFFFFF"); }
    public void setLgTintHex(String hex) { prefs.edit().putString("lg_tint_hex", hex != null ? hex : "#FFFFFF").apply(); }

    public String getLgPreset() { return prefs.getString("lg_preset", "clear"); }

    public boolean isLgFrostedCompare() { return prefs.getBoolean("lg_frosted_compare", false); }
    public void setLgFrostedCompare(boolean v) { prefs.edit().putBoolean("lg_frosted_compare", v).apply(); }

    public boolean isLgTouchGlow() { return prefs.getBoolean("lg_touch_glow", true); }
    public void setLgTouchGlow(boolean v) { prefs.edit().putBoolean("lg_touch_glow", v).apply(); }

    public boolean isLgDynamicLight() { return prefs.getBoolean("lg_dynamic_light", true); }
    public void setLgDynamicLight(boolean v) { prefs.edit().putBoolean("lg_dynamic_light", v).apply(); }

    public boolean isLgSettingsUiEnabled() { return prefs.getBoolean("lg_settings_ui", true); }
    public void setLgSettingsUiEnabled(boolean v) { prefs.edit().putBoolean("lg_settings_ui", v).apply(); }

    public void applyLgPreset(String preset) {
        int op = 18, bl = 5, ref = 38, ed = 90, sat = 175, sh = 42;
        if ("balanced".equals(preset)) {
            op = 28; bl = 10; ref = 30; ed = 80; sat = 165; sh = 48;
        } else if ("tinted".equals(preset)) {
            op = 64; bl = 16; ref = 20; ed = 70; sat = 145; sh = 55;
        } else if ("thick".equals(preset)) {
            op = 36; bl = 12; ref = 54; ed = 96; sat = 185; sh = 72;
        } else {
            preset = "clear";
        }
        prefs.edit()
            .putBoolean("lg_enabled", true)
            .putBoolean("lg_frosted_compare", false)
            .putString("lg_preset", preset)
            .putInt("lg_opacity", op)
            .putInt("lg_blur", bl)
            .putInt("lg_refraction", ref)
            .putInt("lg_edge", ed)
            .putInt("lg_saturate", sat)
            .putInt("lg_shadow", sh)
            .apply();
    }

    public static final String[] ALL_WRITING_LANGS = {
        "fa", "en", "ar", "tr", "ku", "ur",
        "de", "fr", "es", "it", "pt", "ru", "uk",
        "nl", "pl", "sv", "no", "da", "fi", "cs", "ro", "hu",
        "el", "he", "hi", "ko", "id", "vi", "ka", "hy"
    };

    public java.util.List<String> getEnabledLanguages() {
        String raw = prefs.getString("enabled_writing_langs", "fa,en");
        java.util.List<String> list = new java.util.ArrayList<>();
        if (raw != null && !raw.isEmpty()) {
            for (String p : raw.split(",")) {
                String code = p.trim();
                if (!code.isEmpty() && !list.contains(code)) list.add(code);
            }
        }
        if (list.isEmpty()) { list.add("fa"); list.add("en"); }
        return list;
    }

    public boolean isLanguageEnabled(String code) {
        return getEnabledLanguages().contains(code);
    }

    public boolean setLanguageEnabled(String code, boolean enabled) {
        java.util.List<String> list = getEnabledLanguages();
        if (enabled) {
            if (!list.contains(code)) {
                java.util.List<String> ordered = new java.util.ArrayList<>();
                for (String c : ALL_WRITING_LANGS) {
                    if (c.equals(code) || list.contains(c)) ordered.add(c);
                }
                list = ordered;
            }
        } else {
            if (list.size() <= 1 && list.contains(code)) return false;
            list.remove(code);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(list.get(i));
        }
        prefs.edit().putString("enabled_writing_langs", sb.toString()).apply();
        if (!list.contains(getLanguage()) && !list.isEmpty()) {
            setLanguage(list.get(0));
        }
        return true;
    }

    public String getNextLanguage(String current) {
        java.util.List<String> list = getEnabledLanguages();
        if (list.size() <= 1) return list.isEmpty() ? "fa" : list.get(0);
        int idx = list.indexOf(current);
        return list.get((idx + 1) % list.size());
    }

    public int getKeyboardSize() { return prefs.getInt("keyboard_size", 100); }
    public void setKeyboardSize(int v) {
        int clamped = Math.max(75, Math.min(130, v));
        prefs.edit().putInt("keyboard_size", clamped).apply();
    }

    public String getLanguage() { return prefs.getString("lang", "fa"); }
    public void setLanguage(String v) { prefs.edit().putString("lang", v).apply(); }

    public String getFontMode() { return prefs.getString("font_mode", "system"); }
    public void setFontMode(String v) { prefs.edit().putString("font_mode", v).apply(); }

    public int getKeyHeight() { return prefs.getInt("key_height", prefs.getInt("key_size", 100)); }
    public void setKeyHeight(int v) {
        int clamped = Math.max(70, Math.min(140, v));
        prefs.edit().putInt("key_height", clamped).apply();
    }

    public int getKeyWidth() { return prefs.getInt("key_width", 100); }
    public void setKeyWidth(int v) {
        int clamped = Math.max(70, Math.min(125, v));
        prefs.edit().putInt("key_width", clamped).apply();
    }

    public boolean isSwipeEnabled() { return prefs.getBoolean("swipe_typing", true); }
    public void setSwipeEnabled(boolean v) { prefs.edit().putBoolean("swipe_typing", v).apply(); }

    public int getFontSize() { return prefs.getInt("font_size", 100); }
    public void setFontSize(int v) {
        int clamped = Math.max(75, Math.min(140, v));
        prefs.edit().putInt("font_size", clamped).apply();
    }

    public boolean isTopBarEnabled() { return prefs.getBoolean("show_top_bar", false); }
    public boolean isBottomRowBordersEnabled() { return prefs.getBoolean("bottom_row_borders", false); }
    public void setBottomRowBordersEnabled(boolean v) { prefs.edit().putBoolean("bottom_row_borders", v).apply(); }
    public boolean isColoredReturnEnabled() { return prefs.getBoolean("colored_return_key", true); }
    public void setColoredReturnEnabled(boolean v) { prefs.edit().putBoolean("colored_return_key", v).apply(); }
    public String getUiLanguage() { return prefs.getString("ui_language", "fa"); }
    public void setUiLanguage(String lang) { prefs.edit().putString("ui_language", lang).apply(); }
    public int getSoundVolume() { return prefs.getInt("sound_volume", 90); }
    public void setSoundVolume(int v) { prefs.edit().putInt("sound_volume", Math.max(0, Math.min(100, v))).apply(); }
    public int getHapticStrength() { return prefs.getInt("haptic_strength", 55); }
    public void setHapticStrength(int v) { prefs.edit().putInt("haptic_strength", Math.max(10, Math.min(100, v))).apply(); }
    public String getTouchEffect() {
        String fx = prefs.getString("touch_effect", "ripple");
        if ("shatter".equals(fx) || "laser".equals(fx)
                || "rainbow".equals(fx) || "starburst".equals(fx) || "ice".equals(fx)) {
            return "ripple";
        }
        return fx;
    }
    public void setTouchEffect(String v) { prefs.edit().putString("touch_effect", v).apply(); }
    public String getLightEffectLayer() { return prefs.getString("light_effect_layer", "over"); }
    public void setLightEffectLayer(String v) { prefs.edit().putString("light_effect_layer", v).apply(); }

    public java.util.List<String> getPinnedQuickSettings() {
        String raw = prefs.getString("pinned_quick_settings", "clipboard,theme");
        java.util.List<String> out = new java.util.ArrayList<>();
        if (raw != null && !raw.trim().isEmpty()) {
            for (String p : raw.split(",")) {
                String k = p.trim();
                if (!k.isEmpty() && !out.contains(k)) out.add(k);
            }
        }
        return out;
    }

    public boolean isQuickSettingPinned(String id) {
        return getPinnedQuickSettings().contains(id);
    }

    public void togglePinnedQuickSetting(String id) {
        if (id == null || id.isEmpty()) return;
        java.util.List<String> list = getPinnedQuickSettings();
        if (list.contains(id)) {
            list.remove(id);
        } else {
            list.add(0, id);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(list.get(i));
        }
        prefs.edit().putString("pinned_quick_settings", sb.toString()).apply();
    }

    public boolean hasCustomBg() { return prefs.getBoolean("custom_bg_enabled", false); }
    public void setHasCustomBg(boolean v) { prefs.edit().putBoolean("custom_bg_enabled", v).apply(); }
    public int getCustomBgDim() { return prefs.getInt("custom_bg_dim", 38); }
    public void setCustomBgDim(int v) {
        prefs.edit().putInt("custom_bg_dim", Math.max(0, Math.min(85, v))).apply();
    }
    public int getCustomBgVersion() { return prefs.getInt("custom_bg_version", 0); }
    public void bumpCustomBgVersion() {
        prefs.edit().putInt("custom_bg_version", getCustomBgVersion() + 1).apply();
    }
    public static java.io.File getCustomBgFile(Context ctx) {
        return new java.io.File(ctx.getApplicationContext().getFilesDir(), "custom_keyboard_bg.jpg");
    }

    private static void putTyped(org.json.JSONObject mapObj, String key, String type, Object val) throws Exception {
        org.json.JSONObject item = new org.json.JSONObject();
        item.put("t", type);
        item.put("v", val);
        mapObj.put(key, item);
    }

    public String exportToJson() throws Exception {
        return exportToJson(null);
    }

    public String exportToJson(Context ctx) throws Exception {
        org.json.JSONObject root = new org.json.JSONObject();
        root.put("app", "i-keyboard");
        root.put("version", 65);
        org.json.JSONObject mapObj = new org.json.JSONObject();

        // Always export every effective setting explicitly (never empty even on fresh install!)
        putTyped(mapObj, "theme_mode", "s", getThemeMode());
        putTyped(mapObj, "color_theme", "s", getColorTheme());
        putTyped(mapObj, "dark_mode", "b", isDark());
        putTyped(mapObj, "autocorrect_enabled", "b", isAutocorrectEnabled());
        putTyped(mapObj, "show_suggestions", "b", isSuggestionsEnabled());
        putTyped(mapObj, "swipe_typing", "b", isSwipeEnabled());
        putTyped(mapObj, "number_row", "b", isNumberRowEnabled());
        putTyped(mapObj, "show_top_bar", "b", isTopBarEnabled());
        putTyped(mapObj, "bottom_row_borders", "b", isBottomRowBordersEnabled());
        putTyped(mapObj, "colored_return_key", "b", isColoredReturnEnabled());
        putTyped(mapObj, "popup_enabled", "b", isPopupEnabled());
        putTyped(mapObj, "sound_enabled", "b", isSoundEnabled());
        putTyped(mapObj, "haptic_enabled", "b", isHapticEnabled());
        putTyped(mapObj, "glass_intensity", "i", getGlassIntensity());
        putTyped(mapObj, "blur_amount", "i", getBlurAmount());
        putTyped(mapObj, "glass_tint", "i", getGlassTint());
        putTyped(mapObj, "surface_brightness", "i", getSurfaceBrightness());
        putTyped(mapObj, "glass_style", "s", getGlassStyle());
        putTyped(mapObj, "lg_enabled", "b", isLiquidGlassEnabled());
        putTyped(mapObj, "lg_opacity", "i", getLgOpacity());
        putTyped(mapObj, "lg_blur", "i", getLgBlur());
        putTyped(mapObj, "lg_refraction", "i", getLgRefraction());
        putTyped(mapObj, "lg_edge", "i", getLgEdge());
        putTyped(mapObj, "lg_saturate", "i", getLgSaturate());
        putTyped(mapObj, "lg_shadow", "i", getLgShadow());
        putTyped(mapObj, "lg_tint_hex", "s", getLgTintHex());
        putTyped(mapObj, "lg_preset", "s", getLgPreset());
        putTyped(mapObj, "lg_frosted_compare", "b", isLgFrostedCompare());
        putTyped(mapObj, "lg_touch_glow", "b", isLgTouchGlow());
        putTyped(mapObj, "lg_dynamic_light", "b", isLgDynamicLight());
        putTyped(mapObj, "lg_settings_ui", "b", isLgSettingsUiEnabled());
        putTyped(mapObj, "layout_style", "s", getLayoutStyle());
        putTyped(mapObj, "font_mode", "s", getFontMode());
        putTyped(mapObj, "font_size", "i", getFontSize());
        putTyped(mapObj, "keyboard_size", "i", getKeyboardSize());
        putTyped(mapObj, "key_height", "i", getKeyHeight());
        putTyped(mapObj, "key_width", "i", getKeyWidth());
        putTyped(mapObj, "sound_volume", "i", getSoundVolume());
        putTyped(mapObj, "haptic_strength", "i", getHapticStrength());
        putTyped(mapObj, "touch_effect", "s", getTouchEffect());
        putTyped(mapObj, "light_effect_layer", "s", getLightEffectLayer());
        putTyped(mapObj, "pinned_quick_settings", "s", prefs.getString("pinned_quick_settings", "clipboard,theme"));
        putTyped(mapObj, "custom_bg_dim", "i", getCustomBgDim());
        putTyped(mapObj, "lang", "s", getLanguage());
        putTyped(mapObj, "ui_language", "s", getUiLanguage());
        putTyped(mapObj, "enabled_writing_langs", "s", prefs.getString("enabled_writing_langs", "fa,en"));

        // Also preserve any additional keys stored in SharedPreferences
        java.util.Map<String, ?> all = prefs.getAll();
        if (all != null) {
            for (java.util.Map.Entry<String, ?> e : all.entrySet()) {
                String k = e.getKey();
                Object val = e.getValue();
                if (k == null || val == null || mapObj.has(k)) continue;
                if (val instanceof Boolean) {
                    putTyped(mapObj, k, "b", val);
                } else if (val instanceof Integer) {
                    putTyped(mapObj, k, "i", val);
                } else if (val instanceof Long) {
                    putTyped(mapObj, k, "l", val);
                } else if (val instanceof Float) {
                    putTyped(mapObj, k, "f", ((Float) val).doubleValue());
                } else if (val instanceof String) {
                    putTyped(mapObj, k, "s", val);
                }
            }
        }
        root.put("prefs", mapObj);

        if (ctx != null) {
            try {
                String personal = RealtimeLanguageEngine.exportPersonalMemory(ctx);
                if (personal != null && !personal.isEmpty()) {
                    root.put("personal_memory", personal);
                }
            } catch (Throwable ignored) {}
        }
        return root.toString(2);
    }

    public boolean importFromJson(String json) {
        return importFromJson(null, json);
    }

    public boolean importFromJson(Context ctx, String json) {
        try {
            if (json == null) return false;
            String cleaned = json.trim();
            if (cleaned.startsWith("\uFEFF")) cleaned = cleaned.substring(1).trim();
            if (cleaned.isEmpty()) return false;

            org.json.JSONObject root = new org.json.JSONObject(cleaned);
            String appTag = root.optString("app", "");
            if (!"i-keyboard".equals(appTag)) return false;
            org.json.JSONObject mapObj = root.optJSONObject("prefs");
            if (mapObj == null) return false;

            SharedPreferences.Editor ed = prefs.edit();
            ed.clear();
            java.util.Iterator<String> keys = mapObj.keys();
            int count = 0;
            while (keys.hasNext()) {
                String k = keys.next();
                Object rawItem = mapObj.opt(k);
                if (rawItem == null || rawItem == org.json.JSONObject.NULL) continue;
                if (rawItem instanceof org.json.JSONObject) {
                    org.json.JSONObject item = (org.json.JSONObject) rawItem;
                    String t = item.optString("t");
                    if ("b".equals(t)) {
                        ed.putBoolean(k, item.optBoolean("v"));
                        count++;
                    } else if ("i".equals(t)) {
                        ed.putInt(k, item.optInt("v"));
                        count++;
                    } else if ("l".equals(t)) {
                        ed.putLong(k, item.optLong("v"));
                        count++;
                    } else if ("f".equals(t)) {
                        ed.putFloat(k, (float) item.optDouble("v"));
                        count++;
                    } else if ("s".equals(t)) {
                        ed.putString(k, item.optString("v"));
                        count++;
                    }
                } else if (rawItem instanceof Boolean) {
                    ed.putBoolean(k, (Boolean) rawItem);
                    count++;
                } else if (rawItem instanceof Integer) {
                    ed.putInt(k, (Integer) rawItem);
                    count++;
                } else if (rawItem instanceof Long) {
                    ed.putLong(k, (Long) rawItem);
                    count++;
                } else if (rawItem instanceof Double) {
                    ed.putFloat(k, ((Double) rawItem).floatValue());
                    count++;
                } else if (rawItem instanceof String) {
                    ed.putString(k, (String) rawItem);
                    count++;
                }
            }
            // Accept even an empty legacy v1.5 default backup gracefully
            boolean saved = ed.commit();
            if (!saved) return false;

            if (ctx != null && root.has("personal_memory")) {
                try {
                    String personal = root.optString("personal_memory", "");
                    RealtimeLanguageEngine.importPersonalMemory(ctx, personal);
                } catch (Throwable ignored) {}
            }
            return count > 0 || root.has("version");
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean resetAllToDefaults(Context ctx, boolean clearLearnedWords) {
        try {
            boolean ok = prefs.edit().clear().commit();
            setAppDarkOverride(null);
            if (ctx != null) {
                try {
                    java.io.File bgFile = getCustomBgFile(ctx);
                    if (bgFile.exists()) bgFile.delete();
                } catch (Throwable ignored) {}
            }
            if (clearLearnedWords && ctx != null) {
                RealtimeLanguageEngine.clearAllPersonalMemory(ctx);
            }
            return ok;
        } catch (Throwable t) {
            return false;
        }
    }
    public void setTopBarEnabled(boolean v) { prefs.edit().putBoolean("show_top_bar", v).apply(); }

    public boolean isSuggestionsEnabled() { return prefs.getBoolean("show_suggestions", true); }
    public void setSuggestionsEnabled(boolean v) { prefs.edit().putBoolean("show_suggestions", v).apply(); }

    public String getLayoutStyle() { return prefs.getString("layout_style", "ios"); }
    public void setLayoutStyle(String v) { prefs.edit().putString("layout_style", v).apply(); }

    public String getGlassStyle() { return prefs.getString("glass_style", "frosted"); }
    public void setGlassStyle(String v) { prefs.edit().putString("glass_style", v).apply(); }

    public SharedPreferences raw() { return prefs; }
}
