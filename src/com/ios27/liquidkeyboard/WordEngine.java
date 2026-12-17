package com.ios27.liquidkeyboard;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Unified facade for the real-time Gboard-class prediction, autocorrect,
 * next-word context prediction, swipe decoding, and adaptive personal learning engine.
 *
 * Backed by {@link RealtimeLanguageEngine} (34k+ unigrams, 9k+ bigram contexts per major
 * language, O(L) Prefix Trie, SymSpell spatial typo index, Persian morphology & ZWNJ engine,
 * 2-word missing-space splitter, and persistent trigram personal learning).
 */
public class WordEngine {

    // Ultra-light bootstrap lists used ONLY during the first ~25ms while async assets/lm/*.gz loads
    private static final String[] BOOTSTRAP_FA = {
        "سلام","خوبی","چطوری","ممنون","مرسی","ببخشید","لطفاً","حتماً","باشه","عالیه","خیلی",
        "می‌خوام","می‌شه","می‌دونم","می‌تونم","می‌کنم","امروز","فردا","الان","عزیزم","دوستت","دارم"
    };
    private static final String[] BOOTSTRAP_EN = {
        "the","hello","thanks","please","sorry","good","morning","today","tomorrow","great","sure","okay"
    };
    private static final Map<String, String[]> BOOTSTRAP_NEXT_FA = new HashMap<>();
    private static final Map<String, String[]> BOOTSTRAP_NEXT_EN = new HashMap<>();

    static {
        BOOTSTRAP_NEXT_FA.put("سلام", new String[]{"خوبی", "عزیزم", "چطوری"});
        BOOTSTRAP_NEXT_FA.put("صبح", new String[]{"بخیر", "امروز", "زود"});
        BOOTSTRAP_NEXT_FA.put("خسته", new String[]{"نباشید", "نباشی", "شدم"});
        BOOTSTRAP_NEXT_FA.put("خیلی", new String[]{"ممنون", "خوب", "عالیه"});
        BOOTSTRAP_NEXT_EN.put("good", new String[]{"morning", "night", "idea"});
        BOOTSTRAP_NEXT_EN.put("thank", new String[]{"you", "so", "goodness"});
        BOOTSTRAP_NEXT_EN.put("how", new String[]{"are", "about", "much"});
    }

    public static void warmUp(Context ctx, String primaryLang) {
        RealtimeLanguageEngine.warmUp(ctx, primaryLang);
    }

    public static void ensureLanguageLoaded(Context ctx, String langCode) {
        RealtimeLanguageEngine.ensureLoadedAsync(ctx, langCode);
    }

    public static void loadUserMemory(Context ctx) {
        RealtimeLanguageEngine.ensurePersonalLoadedAsync(ctx);
    }

    public static void flushMemory(Context ctx) {
        RealtimeLanguageEngine.flushPersonalAsync(ctx);
    }

    public static RealtimeLanguageEngine.PredictionResult predict(
            Context ctx, String currentWord, String prev1, String prev2, String langCode) {
        return RealtimeLanguageEngine.predict(ctx, currentWord, prev1, prev2, langCode);
    }

    public static List<String> getSuggestions(String currentWord, String prevWord, boolean isFa) {
        return RealtimeLanguageEngine.predict(null, currentWord, prevWord, "", isFa ? "fa" : "en").suggestions;
    }

    public static String getAutoCorrection(String word, boolean isFa) {
        return RealtimeLanguageEngine.predict(null, word, "", "", isFa ? "fa" : "en").autoCorrection;
    }

    public static String getAutoCorrection(Context ctx, String word, String prev1, String prev2, String langCode) {
        return RealtimeLanguageEngine.predict(ctx, word, prev1, prev2, langCode).autoCorrection;
    }

    public static void learnWord(Context ctx, String prevWord, String word, boolean isFa) {
        RealtimeLanguageEngine.learn(ctx, "", prevWord, word, isFa ? "fa" : "en");
    }

    public static void learnWord(Context ctx, String prev2, String prev1, String word, String langCode) {
        RealtimeLanguageEngine.learn(ctx, prev2, prev1, word, langCode);
    }

    public static void recordAutocorrectUndo(Context ctx, String originalTyped, String langCode) {
        RealtimeLanguageEngine.recordAutocorrectRejection(ctx, originalTyped, langCode);
    }

    public static List<String> matchSwipe(String rawPath, boolean isFa) {
        return RealtimeLanguageEngine.matchSwipe(null, rawPath, "", isFa ? "fa" : "en");
    }

    public static List<String> matchSwipe(Context ctx, String rawPath, String prevWord, String langCode) {
        return RealtimeLanguageEngine.matchSwipe(ctx, rawPath, prevWord, langCode);
    }

    public static String normalizePersian(String s) {
        return PersianMorphology.normalize(s);
    }

    // Minimal fallback used only if a call happens before background gzip load finishes (~25ms)
    static List<String> legacyFallbackSuggestions(String currentWord, String prevWord, boolean isFa) {
        List<String> out = new ArrayList<>(3);
        if (currentWord == null || currentWord.trim().isEmpty()) {
            if (prevWord != null && !prevWord.trim().isEmpty()) {
                String p = isFa ? normalizePersian(prevWord.trim()) : prevWord.trim().toLowerCase(Locale.US);
                String[] next = isFa ? BOOTSTRAP_NEXT_FA.get(p) : BOOTSTRAP_NEXT_EN.get(p);
                if (next != null) {
                    for (String n : next) out.add(n);
                }
            }
            return out;
        }
        String q = isFa ? PersianMorphology.stripZwnj(normalizePersian(currentWord.trim())) : currentWord.trim().toLowerCase(Locale.US);
        String[] dict = isFa ? BOOTSTRAP_FA : BOOTSTRAP_EN;
        for (String w : dict) {
            String wn = isFa ? PersianMorphology.stripZwnj(w) : w.toLowerCase(Locale.US);
            if (wn.startsWith(q) && !wn.equals(q)) {
                out.add(w);
                if (out.size() >= 3) break;
            }
        }
        return out;
    }

    static String legacyFallbackAutoCorrect(String word, boolean isFa) {
        return null;
    }

    static List<String> legacyFallbackSwipe(String rawPath, boolean isFa) {
        return new ArrayList<>();
    }
}
