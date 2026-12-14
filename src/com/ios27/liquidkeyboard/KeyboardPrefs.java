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

    public String getLightStyle() { return prefs.getString("light_style", "ios27_3"); }
    public void setLightStyle(String v) { prefs.edit().putString("light_style", v).apply(); }

    public boolean isEffectiveDark(Context ctx) {
        String mode = getThemeMode();
        if ("dark".equals(mode)) return true;
        if ("light".equals(mode)) return false;
        int nightMask = ctx.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return nightMask == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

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
        prefs.edit().putInt("glass_intensity", clamped).apply();
    }

    public int getBgGlassOpacity() { return prefs.getInt("bg_glass_opacity", 52); }
    public void setBgGlassOpacity(int v) {
        int clamped = Math.max(0, Math.min(100, v));
        prefs.edit().putInt("bg_glass_opacity", clamped).apply();
    }

    public int getKeyGlassOpacity() { return prefs.getInt("key_glass_opacity", 58); }
    public void setKeyGlassOpacity(int v) {
        int clamped = Math.max(10, Math.min(100, v));
        prefs.edit().putInt("key_glass_opacity", clamped).apply();
    }

    public int getBgBrightness() { return prefs.getInt("bg_brightness", 50); }
    public void setBgBrightness(int v) {
        int clamped = Math.max(0, Math.min(100, v));
        prefs.edit().putInt("bg_brightness", clamped).apply();
    }

    public int getKeyBrightness() { return prefs.getInt("key_brightness", 55); }
    public void setKeyBrightness(int v) {
        int clamped = Math.max(0, Math.min(100, v));
        prefs.edit().putInt("key_brightness", clamped).apply();
    }

    public String getEmojiStyle() { return prefs.getString("emoji_style", "win11_3d"); }
    public void setEmojiStyle(String v) { prefs.edit().putString("emoji_style", v).apply(); }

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
        int clamped = Math.max(75, Math.min(135, v));
        prefs.edit().putInt("key_height", clamped).apply();
    }

    public int getKeyboardWidth() { return prefs.getInt("keyboard_width", 100); }
    public void setKeyboardWidth(int v) {
        int clamped = Math.max(72, Math.min(100, v));
        prefs.edit().putInt("keyboard_width", clamped).apply();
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
    public String getUiLanguage() { return prefs.getString("ui_language", "fa"); }
    public void setUiLanguage(String lang) { prefs.edit().putString("ui_language", lang).apply(); }
    public int getHapticStrength() { return prefs.getInt("haptic_strength", 55); }
    public void setHapticStrength(int v) { prefs.edit().putInt("haptic_strength", Math.max(10, Math.min(100, v))).apply(); }
    public String getTouchEffect() { return prefs.getString("touch_effect", "ripple"); }
    public void setTouchEffect(String v) { prefs.edit().putString("touch_effect", v).apply(); }
    public String getLightEffectLayer() { return prefs.getString("light_effect_layer", "over"); }
    public void setLightEffectLayer(String v) { prefs.edit().putString("light_effect_layer", v).apply(); }

    public String exportToJson() throws Exception {
        org.json.JSONObject root = new org.json.JSONObject();
        root.put("app", "i-keyboard");
        root.put("version", 32);
        org.json.JSONObject mapObj = new org.json.JSONObject();
        java.util.Map<String, ?> all = prefs.getAll();
        for (java.util.Map.Entry<String, ?> e : all.entrySet()) {
            Object val = e.getValue();
            if (val == null) continue;
            org.json.JSONObject item = new org.json.JSONObject();
            if (val instanceof Boolean) {
                item.put("t", "b"); item.put("v", val);
            } else if (val instanceof Integer) {
                item.put("t", "i"); item.put("v", val);
            } else if (val instanceof Long) {
                item.put("t", "l"); item.put("v", val);
            } else if (val instanceof Float) {
                item.put("t", "f"); item.put("v", ((Float) val).doubleValue());
            } else if (val instanceof String) {
                item.put("t", "s"); item.put("v", val);
            } else {
                continue;
            }
            mapObj.put(e.getKey(), item);
        }
        root.put("prefs", mapObj);
        return root.toString(2);
    }

    public boolean importFromJson(String json) {
        try {
            org.json.JSONObject root = new org.json.JSONObject(json);
            if (!"i-keyboard".equals(root.optString("app"))) return false;
            org.json.JSONObject mapObj = root.optJSONObject("prefs");
            if (mapObj == null) return false;
            SharedPreferences.Editor ed = prefs.edit();
            java.util.Iterator<String> keys = mapObj.keys();
            int count = 0;
            while (keys.hasNext()) {
                String k = keys.next();
                org.json.JSONObject item = mapObj.optJSONObject(k);
                if (item == null) continue;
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
            }
            if (count == 0) return false;
            ed.commit();
            return true;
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
