package com.ios27.liquidkeyboard;

import java.util.HashMap;
import java.util.Map;

/**
 * Keyboard-layout-aware spatial distance and weighted Damerau-Levenshtein model.
 * Scores key proximity on QWERTY, Persian (ISIRI/Gboard), Arabic, Turkish, French,
 * German, Spanish, Russian, and Kurdish layouts, plus Persian phonetic/orthographic confusables.
 */
public final class SpatialKeyboardModel {

    private static final class Pos {
        final float row;
        final float col;
        Pos(float row, float col) {
            this.row = row;
            this.col = col;
        }
    }

    private static final Map<String, Map<Character, Pos>> LAYOUT_COORDS = new HashMap<>();

    static {
        registerLayout("en", new String[]{
            "qwertyuiop",
            "asdfghjkl",
            "zxcvbnm"
        }, new float[]{0f, 0.45f, 1.15f});

        registerLayout("fa", new String[]{
            "ضصثقفغعهخحج",
            "شسیبلاتنمکگ",
            "ظطزرذدپوچ"
        }, new float[]{0f, 0.15f, 0.75f});

        registerLayout("ar", new String[]{
            "ضصثقفغعهخحج",
            "شسيبلاتنمكط",
            "ئءؤرىةوزظ"
        }, new float[]{0f, 0.15f, 0.65f});

        registerLayout("ku", new String[]{
            "چپقڤفغعهخحج",
            "شسیبلاتنمکگ",
            "ێۆزرڕدڵوژ"
        }, new float[]{0f, 0.15f, 0.75f});

        registerLayout("tr", new String[]{
            "qwertyuıopğü",
            "asdfghjklşi",
            "zxcvbnmöç"
        }, new float[]{0f, 0.35f, 0.95f});

        registerLayout("fr", new String[]{
            "azertyuiop",
            "qsdfghjklm",
            "wxcvbn"
        }, new float[]{0f, 0.25f, 0.95f});

        registerLayout("de", new String[]{
            "qwertzuiopü",
            "asdfghjklöä",
            "yxcvbnmß"
        }, new float[]{0f, 0.35f, 0.95f});

        registerLayout("es", new String[]{
            "qwertyuiop",
            "asdfghjklñ",
            "zxcvbnm"
        }, new float[]{0f, 0.35f, 1.05f});

        registerLayout("ru", new String[]{
            "йцукенгшщзх",
            "фывапролджэ",
            "ячсмитьбю"
        }, new float[]{0f, 0.15f, 0.75f});

        LAYOUT_COORDS.put("it", LAYOUT_COORDS.get("en"));
    }

    private static void registerLayout(String lang, String[] rows, float[] rowOffsets) {
        Map<Character, Pos> map = new HashMap<>();
        for (int r = 0; r < rows.length; r++) {
            String rowStr = rows[r];
            float off = r < rowOffsets.length ? rowOffsets[r] : 0f;
            for (int c = 0; c < rowStr.length(); c++) {
                map.put(rowStr.charAt(c), new Pos(r, c + off));
            }
        }
        // Alias shifted / alternate Persian & Latin keys to their primary key positions
        if ("fa".equals(lang)) {
            Pos alif = map.get('ا');
            if (alif != null) map.put('آ', alif);
            Pos ze = map.get('ز');
            if (ze != null) map.put('ژ', ze);
            Pos ye = map.get('ی');
            if (ye != null) map.put('ئ', ye);
            Pos vav = map.get('و');
            if (vav != null) map.put('ؤ', vav);
            Pos he = map.get('ه');
            if (he != null) map.put('ة', he);
        }
        LAYOUT_COORDS.put(lang, map);
    }

    public static float keyDistance(char a, char b, String lang) {
        if (a == b) return 0f;
        Map<Character, Pos> coords = LAYOUT_COORDS.get(lang);
        if (coords == null) coords = LAYOUT_COORDS.get("en");
        Pos pa = coords.get(a);
        Pos pb = coords.get(b);
        if (pa == null || pb == null) return 2.5f;
        float dr = pa.row - pb.row;
        float dc = pa.col - pb.col;
        return (float) Math.sqrt(dr * dr + dc * dc);
    }

    public static boolean areKeysAdjacent(char a, char b, String lang) {
        return a == b || keyDistance(a, b, lang) <= 1.35f;
    }

    /**
     * Weighted substitution cost in [0.0 .. 1.25].
     * Adjacent keys and Persian phonetic/orthographic confusables have much lower cost
     * than distant random keys.
     */
    public static float substitutionCost(char a, char b, String lang) {
        if (a == b) return 0f;

        if ("fa".equals(lang) || "ar".equals(lang)) {
            // Very common Persian orthographic/phonetic confusables
            if ((a == 'ا' && b == 'آ') || (a == 'آ' && b == 'ا')) return 0.22f;
            if ((a == 'ی' && b == 'ئ') || (a == 'ئ' && b == 'ی')) return 0.28f;
            if ((a == 'ک' && b == 'گ') || (a == 'گ' && b == 'ک')) return 0.35f;
            if ((a == 'ب' && b == 'پ') || (a == 'پ' && b == 'ب')) return 0.42f;
            if ((a == 'ج' && b == 'چ') || (a == 'چ' && b == 'ج')) return 0.42f;
            if ((a == 'ز' && b == 'ذ') || (a == 'ذ' && b == 'ز')
                    || (a == 'ز' && b == 'ض') || (a == 'ض' && b == 'ز')
                    || (a == 'ز' && b == 'ظ') || (a == 'ظ' && b == 'ز')
                    || (a == 'ذ' && b == 'ض') || (a == 'ض' && b == 'ذ')
                    || (a == 'ز' && b == 'ژ') || (a == 'ژ' && b == 'ز')) return 0.40f;
            if ((a == 'س' && b == 'ص') || (a == 'ص' && b == 'س')
                    || (a == 'س' && b == 'ث') || (a == 'ث' && b == 'س')
                    || (a == 'ص' && b == 'ث') || (a == 'ث' && b == 'ص')) return 0.40f;
            if ((a == 'ت' && b == 'ط') || (a == 'ط' && b == 'ت')) return 0.40f;
            if ((a == 'ق' && b == 'غ') || (a == 'غ' && b == 'ق')) return 0.40f;
            if ((a == 'ح' && b == 'ه') || (a == 'ه' && b == 'ح')) return 0.42f;
            if ((a == 'ه' && b == 'ع') || (a == 'ع' && b == 'ه')) return 0.48f;
        }

        float dist = keyDistance(a, b, lang);
        if (dist <= 1.15f) return 0.46f;
        if (dist <= 1.60f) return 0.76f;
        if (dist <= 2.25f) return 1.02f;
        return 1.25f;
    }

    /**
     * Spatial-weighted Damerau-Levenshtein edit distance with early exit.
     * Handles:
     * - ZWNJ insertions/deletions at near-zero cost (0.12)
     * - Accidental doubled-character presses at low cost (0.35)
     * - Adjacent key transpositions (e.g. teh -> the) at low cost (0.52)
     * - Spatial key proximity substitutions (0.46 adjacent vs 1.25 distant)
     */
    public static float weightedEditDistance(String typed, String cand, String lang, float maxCost) {
        int n = typed.length();
        int m = cand.length();
        if (n == 0) return m;
        if (m == 0) return n;

        float[][] dp = new float[n + 1][m + 1];
        dp[0][0] = 0f;
        for (int i = 1; i <= n; i++) {
            char c = typed.charAt(i - 1);
            float step = (c == '\u200c') ? 0.12f : 0.92f;
            dp[i][0] = dp[i - 1][0] + step;
        }
        for (int j = 1; j <= m; j++) {
            char c = cand.charAt(j - 1);
            float step = (c == '\u200c' || c == '\'' || c == '\u064b') ? 0.15f : 0.92f;
            dp[0][j] = dp[0][j - 1] + step;
        }

        for (int i = 1; i <= n; i++) {
            char tc = typed.charAt(i - 1);
            float rowMin = Float.MAX_VALUE;
            for (int j = 1; j <= m; j++) {
                char cc = cand.charAt(j - 1);

                // Deletion from typed (extra char user accidentally pressed)
                float delCost;
                if (tc == '\u200c') {
                    delCost = 0.12f;
                } else if (i > 1 && tc == typed.charAt(i - 2)) {
                    // Doubled letter e.g. "سلاام" or "helllo"
                    delCost = 0.34f;
                } else if (j <= m && areKeysAdjacent(tc, cc, lang)) {
                    // Fat-finger extra adjacent key
                    delCost = 0.68f;
                } else {
                    delCost = 0.94f;
                }

                // Insertion into typed (char user missed)
                float insCost;
                if (cc == '\u200c' || cc == '\'' || cc == '\u064b') {
                    insCost = 0.15f;
                } else if (j > 1 && cc == cand.charAt(j - 2)) {
                    // Missed double letter e.g. "helo" -> "hello"
                    insCost = 0.42f;
                } else {
                    insCost = 0.92f;
                }

                float subCost = substitutionCost(tc, cc, lang);

                float v = dp[i - 1][j - 1] + subCost;
                float del = dp[i - 1][j] + delCost;
                if (del < v) v = del;
                float ins = dp[i][j - 1] + insCost;
                if (ins < v) v = ins;

                // Adjacent transposition (Damerau)
                if (i > 1 && j > 1 && tc == cand.charAt(j - 2) && typed.charAt(i - 2) == cc) {
                    float trans = dp[i - 2][j - 2] + 0.52f;
                    if (trans < v) v = trans;
                }

                dp[i][j] = v;
                if (v < rowMin) rowMin = v;
            }
            if (rowMin > maxCost + 0.35f) {
                return maxCost + 1f;
            }
        }
        return dp[n][m];
    }
}
