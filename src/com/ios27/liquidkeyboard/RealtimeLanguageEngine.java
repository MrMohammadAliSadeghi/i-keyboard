package com.ios27.liquidkeyboard;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;

/**
 * Real-time Gboard-class on-device statistical language engine:
 * - Compressed 34k+ unigram & 9k+ bigram models loaded asynchronously from assets/lm/*.gz
 * - O(L) Prefix Trie with Top-K frequency caching
 * - SymSpell delete-1/2 index + spatial keyboard-geometry weighted Damerau-Levenshtein
 * - Persian morphological analyzer & real-time ZWNJ repair
 * - Missing-space 2-word splitter
 * - Noisy-channel probabilistic ranker (unigram + bigram + personal trigram + spatial)
 * - Persistent adaptive personal learning (unigrams, bigrams, trigrams, autocorrect rejections)
 */
public final class RealtimeLanguageEngine {

    private static final String PERSONAL_FILE = "lm_personal_v2.dat";
    private static final int TRIE_TOP_K = 8;
    private static final int TRIE_MAX_CACHE_DEPTH = 10;
    private static final int SYMSPELL_MAX_WORDS = 18000;
    private static final int SYMSPELL_BUCKET_CAP = 6;

    public static final class PredictionResult {
        public final List<String> suggestions;
        public final String autoCorrection;
        public final boolean showVerbatimEscape;

        public PredictionResult(List<String> suggestions, String autoCorrection, boolean showVerbatimEscape) {
            this.suggestions = suggestions;
            this.autoCorrection = autoCorrection;
            this.showVerbatimEscape = showVerbatimEscape;
        }
    }

    private static final class BigramEntry {
        final String word;
        final int score;
        BigramEntry(String word, int score) {
            this.word = word;
            this.score = score;
        }
    }

    private static final class TrieNode {
        char[] keys;
        TrieNode[] children;
        int childCount;
        int[] topIds;
        int topCount;

        void addTopId(int id) {
            if (topCount >= TRIE_TOP_K) return;
            if (topIds == null) topIds = new int[4];
            else if (topCount == topIds.length) topIds = Arrays.copyOf(topIds, Math.min(TRIE_TOP_K, topIds.length * 2));
            topIds[topCount++] = id;
        }

        TrieNode getChild(char c) {
            int lo = 0, hi = childCount - 1;
            while (lo <= hi) {
                int mid = (lo + hi) >>> 1;
                char mk = keys[mid];
                if (mk == c) return children[mid];
                if (mk < c) lo = mid + 1;
                else hi = mid - 1;
            }
            return null;
        }

        TrieNode getOrCreateChild(char c) {
            int lo = 0, hi = childCount - 1;
            while (lo <= hi) {
                int mid = (lo + hi) >>> 1;
                char mk = keys[mid];
                if (mk == c) return children[mid];
                if (mk < c) lo = mid + 1;
                else hi = mid - 1;
            }
            int pos = lo;
            if (keys == null) {
                keys = new char[2];
                children = new TrieNode[2];
            } else if (childCount == keys.length) {
                int nextCap = keys.length < 8 ? keys.length * 2 : keys.length + 6;
                keys = Arrays.copyOf(keys, nextCap);
                children = Arrays.copyOf(children, nextCap);
            }
            if (pos < childCount) {
                System.arraycopy(keys, pos, keys, pos + 1, childCount - pos);
                System.arraycopy(children, pos, children, pos + 1, childCount - pos);
            }
            TrieNode child = new TrieNode();
            keys[pos] = c;
            children[pos] = child;
            childCount++;
            return child;
        }
    }

    private static final class LangModel {
        final String lang;
        final boolean isFa;
        final String[] words;
        final short[] scores;
        final HashMap<String, Integer> exactIndex;      // normalized -> wordId
        final HashMap<String, Integer> cleanIndex;      // zwnj-stripped normalized -> highest-rank wordId
        final Set<String> cleanVocab;                   // for fast morphology checks
        final TrieNode trieRoot;
        final HashMap<String, int[]> deleteIndex;       // SymSpell delete-1 -> top wordIds
        final HashMap<String, BigramEntry[]> bigrams;   // prevWord -> next entries
        final HashMap<Character, int[]> swipeBuckets;   // firstChar -> wordIds (top 14k)

        LangModel(String lang, String[] words, short[] scores,
                  HashMap<String, Integer> exactIndex,
                  HashMap<String, Integer> cleanIndex,
                  TrieNode trieRoot,
                  HashMap<String, int[]> deleteIndex,
                  HashMap<String, BigramEntry[]> bigrams,
                  HashMap<Character, int[]> swipeBuckets) {
            this.lang = lang;
            this.isFa = "fa".equals(lang);
            this.words = words;
            this.scores = scores;
            this.exactIndex = exactIndex;
            this.cleanIndex = cleanIndex;
            this.cleanVocab = cleanIndex.keySet();
            this.trieRoot = trieRoot;
            this.deleteIndex = deleteIndex;
            this.bigrams = bigrams;
            this.swipeBuckets = swipeBuckets;
        }
    }

    private static final class ScoredCandidate {
        final String word;
        final float score;
        final float editCost;
        final int unigramScore;
        final boolean isDirectTypo;
        final boolean isPrefix;
        final boolean isSplit;
        final boolean hasBigram;

        ScoredCandidate(String word, float score, float editCost, int unigramScore,
                        boolean isDirectTypo, boolean isPrefix, boolean isSplit, boolean hasBigram) {
            this.word = word;
            this.score = score;
            this.editCost = editCost;
            this.unigramScore = unigramScore;
            this.isDirectTypo = isDirectTypo;
            this.isPrefix = isPrefix;
            this.isSplit = isSplit;
            this.hasBigram = hasBigram;
        }
    }

    // Direct unambiguous typo / contraction overrides (instant hit before fuzzy search)
    private static final Map<String, String> DIRECT_FA_TYPOS = new HashMap<>();
    private static final Map<String, String> DIRECT_EN_TYPOS = new HashMap<>();

    static {
        DIRECT_FA_TYPOS.put("سلم", "سلام");
        DIRECT_FA_TYPOS.put("سللم", "سلام");
        DIRECT_FA_TYPOS.put("سلاام", "سلام");
        DIRECT_FA_TYPOS.put("ممنن", "ممنون");
        DIRECT_FA_TYPOS.put("ممنوب", "ممنون");
        DIRECT_FA_TYPOS.put("مرس", "مرسی");
        DIRECT_FA_TYPOS.put("ببخش", "ببخشید");
        DIRECT_FA_TYPOS.put("ببخشد", "ببخشید");
        DIRECT_FA_TYPOS.put("خیل", "خیلی");
        DIRECT_FA_TYPOS.put("عاالی", "عالی");
        DIRECT_FA_TYPOS.put("باشع", "باشه");
        DIRECT_FA_TYPOS.put("متشکرمم", "متشکرم");
        DIRECT_FA_TYPOS.put("کیبرد", "کیبورد");
        DIRECT_FA_TYPOS.put("موبال", "موبایل");
        DIRECT_FA_TYPOS.put("انشاالله", "انشالله");
        DIRECT_FA_TYPOS.put("تقریبا", "تقریباً");
        DIRECT_FA_TYPOS.put("کاملا", "کاملاً");
        DIRECT_FA_TYPOS.put("لطفا", "لطفاً");
        DIRECT_FA_TYPOS.put("حتما", "حتماً");
        DIRECT_FA_TYPOS.put("واقعا", "واقعاً");
        DIRECT_FA_TYPOS.put("اصلا", "اصلاً");
        DIRECT_FA_TYPOS.put("فعلا", "فعلاً");
        DIRECT_FA_TYPOS.put("بعدا", "بعداً");
        DIRECT_FA_TYPOS.put("مخصوصا", "مخصوصاً");
        DIRECT_FA_TYPOS.put("معمولا", "معمولاً");
        DIRECT_FA_TYPOS.put("احتمالا", "احتمالاً");
        DIRECT_FA_TYPOS.put("دقیقا", "دقیقاً");
        DIRECT_FA_TYPOS.put("قطعا", "قطعاً");

        DIRECT_EN_TYPOS.put("teh", "the");
        DIRECT_EN_TYPOS.put("hte", "the");
        DIRECT_EN_TYPOS.put("adn", "and");
        DIRECT_EN_TYPOS.put("nad", "and");
        DIRECT_EN_TYPOS.put("taht", "that");
        DIRECT_EN_TYPOS.put("waht", "what");
        DIRECT_EN_TYPOS.put("whta", "what");
        DIRECT_EN_TYPOS.put("wich", "which");
        DIRECT_EN_TYPOS.put("wher", "where");
        DIRECT_EN_TYPOS.put("helo", "hello");
        DIRECT_EN_TYPOS.put("hllo", "hello");
        DIRECT_EN_TYPOS.put("thnaks", "thanks");
        DIRECT_EN_TYPOS.put("thaks", "thanks");
        DIRECT_EN_TYPOS.put("thx", "thanks");
        DIRECT_EN_TYPOS.put("pls", "please");
        DIRECT_EN_TYPOS.put("plz", "please");
        DIRECT_EN_TYPOS.put("sry", "sorry");
        DIRECT_EN_TYPOS.put("becuase", "because");
        DIRECT_EN_TYPOS.put("bcuz", "because");
        DIRECT_EN_TYPOS.put("recieve", "receive");
        DIRECT_EN_TYPOS.put("definately", "definitely");
        DIRECT_EN_TYPOS.put("seperate", "separate");
        DIRECT_EN_TYPOS.put("untill", "until");
        DIRECT_EN_TYPOS.put("freind", "friend");
        DIRECT_EN_TYPOS.put("thier", "their");
        DIRECT_EN_TYPOS.put("wierd", "weird");
        DIRECT_EN_TYPOS.put("beleive", "believe");
        DIRECT_EN_TYPOS.put("tommorow", "tomorrow");
        DIRECT_EN_TYPOS.put("tomorow", "tomorrow");
        DIRECT_EN_TYPOS.put("keybord", "keyboard");
        DIRECT_EN_TYPOS.put("mesage", "message");
        DIRECT_EN_TYPOS.put("dont", "don't");
        DIRECT_EN_TYPOS.put("cant", "can't");
        DIRECT_EN_TYPOS.put("wont", "won't");
        DIRECT_EN_TYPOS.put("im", "I'm");
        DIRECT_EN_TYPOS.put("ive", "I've");
        DIRECT_EN_TYPOS.put("ill", "I'll");
        DIRECT_EN_TYPOS.put("youre", "you're");
        DIRECT_EN_TYPOS.put("thats", "that's");
        DIRECT_EN_TYPOS.put("didnt", "didn't");
        DIRECT_EN_TYPOS.put("doesnt", "doesn't");
        DIRECT_EN_TYPOS.put("isnt", "isn't");
        DIRECT_EN_TYPOS.put("wasnt", "wasn't");
        DIRECT_EN_TYPOS.put("havent", "haven't");
        DIRECT_EN_TYPOS.put("couldnt", "couldn't");
        DIRECT_EN_TYPOS.put("wouldnt", "wouldn't");
        DIRECT_EN_TYPOS.put("shouldnt", "shouldn't");
        DIRECT_EN_TYPOS.put("alot", "a lot");
        DIRECT_EN_TYPOS.put("rly", "really");
        DIRECT_EN_TYPOS.put("prolly", "probably");
        DIRECT_EN_TYPOS.put("i", "I");
    }

    private static final ExecutorService IO_EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "lm-engine-io");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });

    private static final ConcurrentHashMap<String, LangModel> MODELS = new ConcurrentHashMap<>();
    private static final Set<String> LOADING = Collections.synchronizedSet(new HashSet<String>());

    // Personal adaptive memory (per language code, guarded by PERSONAL_LOCK)
    private static final Object PERSONAL_LOCK = new Object();
    private static final Map<String, LinkedHashMap<String, Integer>> PERSONAL_UNI = new HashMap<>();
    private static final Map<String, LinkedHashMap<String, List<String>>> PERSONAL_BI = new HashMap<>();
    private static final Map<String, LinkedHashMap<String, List<String>>> PERSONAL_TRI = new HashMap<>();
    private static final Map<String, Set<String>> REJECTED_AUTOCORRECT = new HashMap<>();
    private static volatile boolean personalLoaded = false;
    private static int dirtyWriteCounter = 0;

    private static String normalizeLang(String lang) {
        if (lang == null || lang.isEmpty()) return "fa";
        String l = lang.toLowerCase(Locale.US).trim();
        int dash = l.indexOf('-');
        if (dash > 0) l = l.substring(0, dash);
        int under = l.indexOf('_');
        if (under > 0) l = l.substring(0, under);
        return l.isEmpty() ? "en" : l;
    }

    public static void reloadLanguageAsync(Context ctx, String langCode) {
        if (ctx == null) return;
        String lang = normalizeLang(langCode);
        MODELS.remove(lang);
        ensureLoadedAsync(ctx, lang);
    }

    public static void unloadLanguage(String langCode) {
        String lang = normalizeLang(langCode);
        if (!"fa".equals(lang) && !"en".equals(lang)) {
            MODELS.remove(lang);
        }
    }

    public static void warmUp(Context ctx, String primaryLang) {
        if (ctx == null) return;
        final Context appCtx = ctx.getApplicationContext();
        final String lang = normalizeLang(primaryLang);
        ensurePersonalLoadedAsync(appCtx);
        ensureLoadedAsync(appCtx, lang);
        if (!"fa".equals(lang)) ensureLoadedAsync(appCtx, "fa");
        if (!"en".equals(lang)) ensureLoadedAsync(appCtx, "en");
    }

    public static void ensureLoadedAsync(Context ctx, String langCode) {
        if (ctx == null) return;
        final String lang = normalizeLang(langCode);
        if (MODELS.containsKey(lang)) return;
        if (!LOADING.add(lang)) return;
        final Context appCtx = ctx.getApplicationContext();
        IO_EXEC.execute(() -> {
            try {
                LangModel model = loadFromDiskOrAssets(appCtx, lang);
                if (model != null) {
                    MODELS.put(lang, model);
                }
            } catch (Throwable ignored) {
            } finally {
                LOADING.remove(lang);
            }
        });
    }

    private static LangModel loadFromDiskOrAssets(Context ctx, String lang) {
        // 1. Prefer downloaded on-demand language pack in filesDir/lm/<lang>_u.gz
        try {
            File dlUni = LanguagePackManager.getDownloadedPackFile(ctx, lang);
            if (dlUni.exists() && dlUni.length() > 256) {
                File dlBi = new File(dlUni.getParentFile(), lang + "_b.gz");
                try (InputStream uIn = new FileInputStream(dlUni);
                     InputStream bIn = dlBi.exists() ? new FileInputStream(dlBi) : null) {
                    LangModel m = parseStreams(lang, uIn, bIn);
                    if (m != null) return m;
                }
            }
        } catch (Throwable ignored) {}
        // 2. Fallback to bundled APK assets (fa & en)
        return loadFromAssets(ctx.getAssets(), lang);
    }

    /**
     * Synchronous loader from a filesystem directory (used by standalone tests/benchmarks).
     */
    public static boolean loadFromDirectorySync(File lmDir, String langCode) {
        String lang = normalizeLang(langCode);
        if (lmDir == null || !lmDir.isDirectory()) return false;
        File uniFile = new File(lmDir, lang + "_u.gz");
        if (!uniFile.exists()) return false;
        File biFile = new File(lmDir, lang + "_b.gz");
        try (InputStream uIn = new FileInputStream(uniFile);
             InputStream bIn = biFile.exists() ? new FileInputStream(biFile) : null) {
            LangModel model = parseStreams(lang, uIn, bIn);
            if (model != null) {
                MODELS.put(lang, model);
                return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static LangModel loadFromAssets(AssetManager assets, String lang) {
        if (assets == null) return null;
        InputStream uIn = null;
        InputStream bIn = null;
        try {
            uIn = assets.open("lm/" + lang + "_u.gz");
            try {
                bIn = assets.open("lm/" + lang + "_b.gz");
            } catch (Throwable ignored) {
                bIn = null;
            }
            return parseStreams(lang, uIn, bIn);
        } catch (Throwable ignored) {
            return null;
        } finally {
            try { if (uIn != null) uIn.close(); } catch (Throwable ignored) {}
            try { if (bIn != null) bIn.close(); } catch (Throwable ignored) {}
        }
    }

    private static LangModel parseStreams(String lang, InputStream uniGz, InputStream biGz) throws Exception {
        boolean isFa = "fa".equals(lang);
        ArrayList<String> wordList = new ArrayList<>(35000);
        ArrayList<Short> scoreList = new ArrayList<>(35000);

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new GZIPInputStream(uniGz), StandardCharsets.UTF_8), 16384)) {
            String line;
            while ((line = br.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                String w = line.substring(0, tab);
                int s = 50;
                try {
                    s = Integer.parseInt(line.substring(tab + 1));
                } catch (Throwable ignored) {}
                wordList.add(w);
                scoreList.add((short) Math.max(1, Math.min(255, s)));
            }
        }

        int n = wordList.size();
        String[] words = wordList.toArray(new String[0]);
        short[] scores = new short[n];
        HashMap<String, Integer> exactIndex = new HashMap<>((int) (n * 1.4f));
        HashMap<String, Integer> cleanIndex = new HashMap<>((int) (n * 1.4f));
        TrieNode trieRoot = new TrieNode();
        HashMap<String, int[]> deleteIndex = new HashMap<>(90000);
        HashMap<Character, ArrayList<Integer>> swipeLists = new HashMap<>(48);

        for (int i = 0; i < n; i++) {
            String w = words[i];
            scores[i] = scoreList.get(i);
            String norm = normalizeForLang(w, isFa);
            String clean = isFa ? PersianMorphology.stripZwnj(norm) : norm;

            if (!exactIndex.containsKey(norm)) exactIndex.put(norm, i);
            if (!cleanIndex.containsKey(clean)) cleanIndex.put(clean, i);
            else if (isFa && w.indexOf('\u200c') >= 0) {
                // Prefer canonical ZWNJ form when scores are close
                int existingId = cleanIndex.get(clean);
                if (words[existingId].indexOf('\u200c') < 0 && scores[i] + 35 >= scores[existingId]) {
                    cleanIndex.put(clean, i);
                }
            }

            // Insert into Prefix Trie (keyed by ZWNJ-stripped normalized string for instant prefix lookup)
            TrieNode cur = trieRoot;
            int cLen = clean.length();
            for (int d = 0; d < cLen; d++) {
                cur = cur.getOrCreateChild(clean.charAt(d));
                if (d < TRIE_MAX_CACHE_DEPTH) {
                    cur.addTopId(i);
                }
            }

            // SymSpell Delete-1 Index for top frequent words
            if (i < SYMSPELL_MAX_WORDS && cLen >= 3 && cLen <= 18) {
                for (int k = 0; k < cLen; k++) {
                    String del = deleteCharAt(clean, k);
                    int[] bucket = deleteIndex.get(del);
                    if (bucket == null) {
                        deleteIndex.put(del, new int[]{i});
                    } else if (bucket.length < SYMSPELL_BUCKET_CAP) {
                        boolean dup = false;
                        for (int id : bucket) {
                            if (id == i) { dup = true; break; }
                        }
                        if (!dup) {
                            int[] next = Arrays.copyOf(bucket, bucket.length + 1);
                            next[bucket.length] = i;
                            deleteIndex.put(del, next);
                        }
                    }
                }
            }

            // Swipe first-char buckets (top 14,000 words)
            if (i < 14000 && cLen >= 2) {
                char fc = clean.charAt(0);
                ArrayList<Integer> bList = swipeLists.get(fc);
                if (bList == null) {
                    bList = new ArrayList<>(256);
                    swipeLists.put(fc, bList);
                }
                bList.add(i);
            }
        }

        HashMap<Character, int[]> swipeBuckets = new HashMap<>(swipeLists.size() * 2);
        for (Map.Entry<Character, ArrayList<Integer>> en : swipeLists.entrySet()) {
            ArrayList<Integer> lst = en.getValue();
            int[] arr = new int[lst.size()];
            for (int j = 0; j < lst.size(); j++) arr[j] = lst.get(j);
            swipeBuckets.put(en.getKey(), arr);
        }

        HashMap<String, BigramEntry[]> bigrams = new HashMap<>(12000);
        if (biGz != null) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new GZIPInputStream(biGz), StandardCharsets.UTF_8), 16384)) {
                String line;
                while ((line = br.readLine()) != null) {
                    int tab = line.indexOf('\t');
                    if (tab <= 0 || tab + 1 >= line.length()) continue;
                    String prev = normalizeForLang(line.substring(0, tab), isFa);
                    String[] parts = line.substring(tab + 1).split(",");
                    ArrayList<BigramEntry> entries = new ArrayList<>(parts.length);
                    for (String p : parts) {
                        int col = p.lastIndexOf(':');
                        if (col > 0 && col + 1 < p.length()) {
                            String nw = p.substring(0, col);
                            int sc = 120;
                            try { sc = Integer.parseInt(p.substring(col + 1)); } catch (Throwable ignored) {}
                            entries.add(new BigramEntry(nw, sc));
                        }
                    }
                    if (!entries.isEmpty()) {
                        BigramEntry[] arr = entries.toArray(new BigramEntry[0]);
                        bigrams.put(prev, arr);
                        if (isFa) {
                            String pClean = PersianMorphology.stripZwnj(prev);
                            if (!bigrams.containsKey(pClean)) bigrams.put(pClean, arr);
                        }
                    }
                }
            }
        }

        return new LangModel(lang, words, scores, exactIndex, cleanIndex, trieRoot, deleteIndex, bigrams, swipeBuckets);
    }

    private static String deleteCharAt(String s, int idx) {
        int len = s.length();
        char[] buf = new char[len - 1];
        if (idx > 0) s.getChars(0, idx, buf, 0);
        if (idx + 1 < len) s.getChars(idx + 1, len, buf, idx);
        return new String(buf);
    }

    private static String normalizeForLang(String s, boolean isFa) {
        if (s == null) return "";
        return isFa ? PersianMorphology.normalize(s) : s.toLowerCase(Locale.US);
    }

    private static String stripEdgePunct(String s) {
        if (s == null || s.isEmpty()) return "";
        int start = 0, end = s.length();
        while (start < end && isPunct(s.charAt(start))) start++;
        while (end > start && isPunct(s.charAt(end - 1))) end--;
        return s.substring(start, end);
    }

    private static boolean isPunct(char c) {
        return c == '.' || c == ',' || c == '،' || c == '؟' || c == '?' || c == '!'
                || c == '؛' || c == ':' || c == ')' || c == '(' || c == '»' || c == '«'
                || c == '"' || c == '”' || c == '“' || c == ';';
    }

    private static boolean shouldSkipAutoCorrect(String raw, boolean isFa) {
        if (raw == null || raw.length() < 2 || raw.length() > 24) return true;
        int upperCount = 0;
        int letterCount = 0;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isDigit(c) || c == '@' || c == '_' || c == '/' || c == '\\' || c == '#' || c == '.') {
                return true;
            }
            if (!isFa && Character.isLetter(c)) {
                letterCount++;
                if (Character.isUpperCase(c)) upperCount++;
            }
        }
        // Protect ALL-CAPS acronyms like API, CPU, HTTP, OK
        if (!isFa && letterCount >= 2 && upperCount == letterCount) return true;
        return false;
    }

    private static String collapseToSingle(String s) {
        if (s.length() < 3) return s;
        StringBuilder sb = new StringBuilder(s.length());
        sb.append(s.charAt(0));
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) != s.charAt(i - 1)) sb.append(s.charAt(i));
        }
        return sb.toString();
    }

    private static String collapseToDouble(String s) {
        if (s.length() < 3) return s;
        StringBuilder sb = new StringBuilder(s.length());
        int run = 1;
        sb.append(s.charAt(0));
        for (int i = 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == s.charAt(i - 1)) {
                run++;
                if (run <= 2) sb.append(c);
            } else {
                run = 1;
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String matchCase(String typed, String replacement, boolean isFa) {
        if (isFa || typed == null || typed.isEmpty() || replacement == null || replacement.isEmpty()) {
            return replacement;
        }
        // Keep proper "I" / "I'm" capitalization
        if (replacement.equals("I") || replacement.startsWith("I'")) return replacement;
        if (Character.isUpperCase(typed.charAt(0)) && Character.isLowerCase(replacement.charAt(0))) {
            return Character.toUpperCase(replacement.charAt(0)) + replacement.substring(1);
        }
        return replacement;
    }

    // ==================== CORE REAL-TIME PREDICTION API ====================

    public static PredictionResult predict(Context ctx, String currentWord, String prev1, String prev2, String langCode) {
        String lang = normalizeLang(langCode);
        boolean isFa = "fa".equals(lang);
        if (ctx != null) {
            ensurePersonalLoadedAsync(ctx);
            ensureLoadedAsync(ctx, lang);
        }
        LangModel model = MODELS.get(lang);
        if (model == null) {
            // Only use Persian/English bootstrap fallback for fa/en; for other languages without downloaded pack,
            // still provide personal adaptive memory suggestions!
            if ("fa".equals(lang) || "en".equals(lang)) {
                List<String> fb = WordEngine.legacyFallbackSuggestions(currentWord, prev1, isFa);
                String fbAuto = WordEngine.legacyFallbackAutoCorrect(currentWord, isFa);
                return new PredictionResult(fb, fbAuto, fbAuto != null && !fbAuto.equals(currentWord));
            }
            return predictPersonalOnly(currentWord, prev1, prev2, lang);
        }

        String p1Clean = stripEdgePunct(prev1 == null ? "" : prev1.trim());
        String p2Clean = stripEdgePunct(prev2 == null ? "" : prev2.trim());
        String p1Norm = normalizeForLang(p1Clean, isFa);
        String p2Norm = normalizeForLang(p2Clean, isFa);

        // Mode 1: Next-word prediction (cursor after space/punctuation)
        if (currentWord == null || currentWord.trim().isEmpty()) {
            List<String> next = predictNextWords(model, p2Norm, p1Norm);
            return new PredictionResult(next, null, false);
        }

        // Mode 2: Active word completion + spatial typo correction + ZWNJ + word splitting
        String typed = currentWord.trim();
        String norm = normalizeForLang(typed, isFa);
        String clean = isFa ? PersianMorphology.stripZwnj(norm) : norm;

        // Preload bigram map for prev1 for fast contextual boosting
        Map<String, Integer> biBoostMap = buildContextBoostMap(model, p2Norm, p1Norm);

        // Track candidate best scores (deduplicated by display word)
        Map<String, ScoredCandidate> candMap = new LinkedHashMap<>();

        // 2a. Check direct unambiguous typo/contraction map
        String directFix = isFa ? DIRECT_FA_TYPOS.get(norm) : DIRECT_EN_TYPOS.get(norm);
        if (directFix == null && isFa) directFix = DIRECT_FA_TYPOS.get(clean);
        if (directFix != null && !directFix.equals(typed)) {
            String fmt = matchCase(typed, directFix, isFa);
            int uni = lookupUnigramScore(model, directFix);
            int bi = lookupContextBoost(biBoostMap, directFix, isFa);
            addCandidate(candMap, new ScoredCandidate(fmt, 340f + uni * 0.4f + bi * 0.45f,
                    0.15f, Math.max(uni, 200), true, false, false, bi > 0));
        }

        // 2b. Persian ZWNJ exact match & morphological ZWNJ repair
        if (isFa) {
            Integer canonicalId = model.cleanIndex.get(clean);
            if (canonicalId != null) {
                String canonical = model.words[canonicalId];
                if (!canonical.equals(typed)) {
                    int uni = model.scores[canonicalId];
                    int bi = lookupContextBoost(biBoostMap, canonical, true);
                    boolean isZwnjUpgrade = canonical.indexOf('\u200c') >= 0 && typed.indexOf('\u200c') < 0;
                    float bonus = isZwnjUpgrade ? 275f : 230f;
                    addCandidate(candMap, new ScoredCandidate(canonical, bonus + uni * 0.45f + bi * 0.45f,
                            0.12f, uni, false, false, false, bi > 0));
                }
            }
            String morphZwnj = PersianMorphology.repairZwnj(typed, model.cleanVocab);
            if (morphZwnj != null && !morphZwnj.equals(typed)) {
                int uni = Math.max(150, lookupUnigramScore(model, morphZwnj));
                int bi = lookupContextBoost(biBoostMap, morphZwnj, true);
                addCandidate(candMap, new ScoredCandidate(morphZwnj, 265f + uni * 0.35f + bi * 0.4f,
                        0.14f, uni, false, false, false, bi > 0));
            }
        }

        // 2c. Personal memory prefix matches (learns user's names, slang, jargon)
        synchronized (PERSONAL_LOCK) {
            LinkedHashMap<String, Integer> uMap = PERSONAL_UNI.get(lang);
            if (uMap != null && !uMap.isEmpty()) {
                for (Map.Entry<String, Integer> en : uMap.entrySet()) {
                    String uw = en.getKey();
                    String uNorm = normalizeForLang(uw, isFa);
                    String uClean = isFa ? PersianMorphology.stripZwnj(uNorm) : uNorm;
                    if (uClean.startsWith(clean) && !uNorm.equals(norm)) {
                        String fmt = matchCase(typed, uw, isFa);
                        int cnt = en.getValue();
                        int bi = lookupContextBoost(biBoostMap, uw, isFa);
                        float lenPen = Math.max(0, uClean.length() - clean.length()) * 3.0f;
                        float score = 190f + Math.min(90f, 30f + cnt * 14f) + bi * 0.55f - lenPen;
                        addCandidate(candMap, new ScoredCandidate(fmt, score, 0f, 175, false, true, false, bi > 0));
                    }
                }
            }
        }

        // 2d. Fast O(L) Trie Prefix Completions (with bigram context boosting!)
        boolean hasPrefixHits = collectTriePrefixCandidates(model, typed, norm, clean, biBoostMap, candMap);

        // 2e. Context-bigram prefix match: if prevWord strongly predicts a word starting with typed!
        if (!biBoostMap.isEmpty() && clean.length() >= 1) {
            BigramEntry[] bList = model.bigrams.get(p1Norm);
            if (bList == null && isFa) bList = model.bigrams.get(PersianMorphology.stripZwnj(p1Norm));
            if (bList != null) {
                for (BigramEntry be : bList) {
                    String bwClean = isFa ? PersianMorphology.stripZwnj(normalizeForLang(be.word, true)) : be.word.toLowerCase(Locale.US);
                    if (bwClean.startsWith(clean) && !bwClean.equals(clean)) {
                        String fmt = matchCase(typed, be.word, isFa);
                        int uni = Math.max(120, lookupUnigramScore(model, be.word));
                        float lenPen = Math.max(0, bwClean.length() - clean.length()) * 2.2f;
                        float score = 235f + uni * 0.35f + be.score * 0.65f - lenPen;
                        addCandidate(candMap, new ScoredCandidate(fmt, score, 0f, uni, false, true, false, true));
                        hasPrefixHits = true;
                    }
                }
            }
        }

        // 2f. Dynamic Persian Morphological Completions (handles productive inflections beyond static dict)
        if (isFa && clean.length() >= 3) {
            List<String> morphComps = PersianMorphology.generateDynamicCompletions(typed, model.cleanVocab);
            for (int i = 0; i < morphComps.size(); i++) {
                String mc = morphComps.get(i);
                if (!mc.equals(typed)) {
                    addCandidate(candMap, new ScoredCandidate(mc, 225f - i * 8f, 0f, 145, false, true, false, false));
                    hasPrefixHits = true;
                }
            }
        }

        // 2g. Repeated-letter collapse check (e.g. "سلاااام" -> "سلام", "helllllo" -> "hello")
        if (clean.length() >= 3) {
            String c2 = collapseToDouble(clean);
            String c1 = collapseToSingle(clean);
            checkCollapsedHit(model, typed, clean, c2, biBoostMap, candMap);
            if (!c1.equals(c2)) {
                checkCollapsedHit(model, typed, clean, c1, biBoostMap, candMap);
            }
        }

        // 2h. SymSpell Spatial Fuzzy Correction (Edit Distance 1 & 2, < 0.8ms!)
        if (clean.length() >= 2 && clean.length() <= 20) {
            collectSymSpellCandidates(model, typed, norm, clean, hasPrefixHits, biBoostMap, candMap);
        }

        // 2i. Missing-space 2-word split detector (e.g. "سلامخوبی" -> "سلام خوبی", "thankyou" -> "thank you")
        boolean exactValid = isKnownValidWord(model, typed, norm, clean, lang);
        if (!exactValid && clean.length() >= 5 && clean.length() <= 20) {
            checkTwoWordSplit(model, typed, clean, biBoostMap, candMap);
        }

        // Sort candidates by unified noisy-channel score descending
        List<ScoredCandidate> ranked = new ArrayList<>(candMap.values());
        Collections.sort(ranked, new Comparator<ScoredCandidate>() {
            @Override
            public int compare(ScoredCandidate a, ScoredCandidate b) {
                return Float.compare(b.score, a.score);
            }
        });

        // Decide whether high-confidence autocorrect should activate on Space / Punctuation
        String autoFix = decideAutoCorrection(model, typed, norm, clean, exactValid, ranked, lang);

        // Build final top-3 suggestion strip
        List<String> out = new ArrayList<>(3);
        if (autoFix != null && !autoFix.equals(typed)) {
            out.add(autoFix);
        }
        for (ScoredCandidate sc : ranked) {
            if (out.size() >= 3) break;
            if (!out.contains(sc.word) && !sc.word.equals(typed)) {
                out.add(sc.word);
            }
        }

        boolean showVerbatim = (autoFix != null && !autoFix.equals(typed) && !shouldSkipAutoCorrect(typed, isFa));
        return new PredictionResult(out, autoFix, showVerbatim);
    }

    private static PredictionResult predictPersonalOnly(String currentWord, String prev1, String prev2, String lang) {
        List<String> out = new ArrayList<>(3);
        String p1 = prev1 != null ? stripEdgePunct(prev1.trim()).toLowerCase(Locale.US) : "";
        String p2 = prev2 != null ? stripEdgePunct(prev2.trim()).toLowerCase(Locale.US) : "";
        synchronized (PERSONAL_LOCK) {
            if (currentWord == null || currentWord.trim().isEmpty()) {
                if (!p2.isEmpty() && !p1.isEmpty()) {
                    LinkedHashMap<String, List<String>> tri = PERSONAL_TRI.get(lang);
                    if (tri != null && tri.get(p2 + " " + p1) != null) {
                        for (String s : tri.get(p2 + " " + p1)) {
                            if (!out.contains(s)) out.add(s);
                            if (out.size() >= 3) break;
                        }
                    }
                }
                if (out.size() < 3 && !p1.isEmpty()) {
                    LinkedHashMap<String, List<String>> bi = PERSONAL_BI.get(lang);
                    if (bi != null && bi.get(p1) != null) {
                        for (String s : bi.get(p1)) {
                            if (!out.contains(s)) out.add(s);
                            if (out.size() >= 3) break;
                        }
                    }
                }
            } else {
                String q = currentWord.trim().toLowerCase(Locale.US);
                LinkedHashMap<String, Integer> uni = PERSONAL_UNI.get(lang);
                if (uni != null) {
                    for (String w : uni.keySet()) {
                        if (w.toLowerCase(Locale.US).startsWith(q) && !w.equalsIgnoreCase(q)) {
                            out.add(w);
                            if (out.size() >= 3) break;
                        }
                    }
                }
            }
        }
        return new PredictionResult(out, null, false);
    }

    private static void addCandidate(Map<String, ScoredCandidate> map, ScoredCandidate cand) {
        ScoredCandidate prev = map.get(cand.word);
        if (prev == null || cand.score > prev.score) {
            map.put(cand.word, cand);
        }
    }

    private static int lookupUnigramScore(LangModel model, String word) {
        String norm = normalizeForLang(word, model.isFa);
        Integer id = model.exactIndex.get(norm);
        if (id == null && model.isFa) id = model.cleanIndex.get(PersianMorphology.stripZwnj(norm));
        return id != null ? model.scores[id] : 80;
    }

    private static Map<String, Integer> buildContextBoostMap(LangModel model, String p2Norm, String p1Norm) {
        Map<String, Integer> map = new HashMap<>(16);
        if (p1Norm == null || p1Norm.isEmpty()) return map;

        // Corpus bigrams
        BigramEntry[] bList = model.bigrams.get(p1Norm);
        if (bList == null && model.isFa) bList = model.bigrams.get(PersianMorphology.stripZwnj(p1Norm));
        if (bList != null) {
            for (BigramEntry be : bList) {
                String k = model.isFa ? PersianMorphology.stripZwnj(normalizeForLang(be.word, true)) : be.word.toLowerCase(Locale.US);
                map.put(k, Math.max(map.getOrDefault(k, 0), be.score));
            }
        }

        // Personal bigrams & trigrams (even higher weight!)
        synchronized (PERSONAL_LOCK) {
            LinkedHashMap<String, List<String>> pBi = PERSONAL_BI.get(model.lang);
            if (pBi != null) {
                List<String> lst = pBi.get(p1Norm);
                if (lst != null) {
                    for (int i = 0; i < lst.size(); i++) {
                        String k = model.isFa ? PersianMorphology.stripZwnj(normalizeForLang(lst.get(i), true)) : lst.get(i).toLowerCase(Locale.US);
                        map.put(k, Math.max(map.getOrDefault(k, 0), 275 - i * 25));
                    }
                }
            }
            if (p2Norm != null && !p2Norm.isEmpty()) {
                LinkedHashMap<String, List<String>> pTri = PERSONAL_TRI.get(model.lang);
                if (pTri != null) {
                    List<String> lst = pTri.get(p2Norm + " " + p1Norm);
                    if (lst != null) {
                        for (int i = 0; i < lst.size(); i++) {
                            String k = model.isFa ? PersianMorphology.stripZwnj(normalizeForLang(lst.get(i), true)) : lst.get(i).toLowerCase(Locale.US);
                            map.put(k, Math.max(map.getOrDefault(k, 0), 330 - i * 30));
                        }
                    }
                }
            }
        }
        return map;
    }

    private static int lookupContextBoost(Map<String, Integer> boostMap, String candidate, boolean isFa) {
        if (boostMap.isEmpty()) return 0;
        String k = isFa ? PersianMorphology.stripZwnj(normalizeForLang(candidate, true)) : candidate.toLowerCase(Locale.US);
        Integer v = boostMap.get(k);
        return v != null ? v : 0;
    }

    private static boolean collectTriePrefixCandidates(LangModel model, String typed, String norm, String clean,
                                                       Map<String, Integer> biBoostMap,
                                                       Map<String, ScoredCandidate> candMap) {
        TrieNode node = model.trieRoot;
        for (int i = 0; i < clean.length(); i++) {
            node = node.getChild(clean.charAt(i));
            if (node == null) return false;
        }
        boolean foundAny = false;
        if (node.topCount > 0) {
            for (int i = 0; i < node.topCount; i++) {
                int id = node.topIds[i];
                String w = model.words[id];
                String wNorm = normalizeForLang(w, model.isFa);
                if (wNorm.equals(norm)) continue;
                String wClean = model.isFa ? PersianMorphology.stripZwnj(wNorm) : wNorm;
                String fmt = matchCase(typed, w, model.isFa);
                int uni = model.scores[id];
                int bi = lookupContextBoost(biBoostMap, w, model.isFa);
                float lenPen = Math.max(0, wClean.length() - clean.length()) * 3.0f;
                float zwnjBonus = (model.isFa && w.indexOf('\u200c') >= 0) ? 14f : 0f;
                float score = 205f + uni * 0.48f + bi * 0.52f + zwnjBonus - lenPen;
                addCandidate(candMap, new ScoredCandidate(fmt, score, 0f, uni, false, true, false, bi > 0));
                foundAny = true;
            }
        } else {
            // Deeper than TRIE_MAX_CACHE_DEPTH: small bounded DFS (up to 6 hits)
            ArrayList<Integer> deepIds = new ArrayList<>(6);
            dfsCollectIds(node, deepIds, 6, 8);
            for (int id : deepIds) {
                String w = model.words[id];
                String wNorm = normalizeForLang(w, model.isFa);
                if (wNorm.equals(norm)) continue;
                String fmt = matchCase(typed, w, model.isFa);
                int uni = model.scores[id];
                int bi = lookupContextBoost(biBoostMap, w, model.isFa);
                float score = 210f + uni * 0.45f + bi * 0.50f;
                addCandidate(candMap, new ScoredCandidate(fmt, score, 0f, uni, false, true, false, bi > 0));
                foundAny = true;
            }
        }
        return foundAny;
    }

    private static void dfsCollectIds(TrieNode node, List<Integer> out, int maxHits, int maxDepth) {
        if (node == null || out.size() >= maxHits || maxDepth < 0) return;
        if (node.topCount > 0) {
            for (int i = 0; i < node.topCount && out.size() < maxHits; i++) {
                if (!out.contains(node.topIds[i])) out.add(node.topIds[i]);
            }
        }
        for (int i = 0; i < node.childCount && out.size() < maxHits; i++) {
            dfsCollectIds(node.children[i], out, maxHits, maxDepth - 1);
        }
    }

    private static void checkCollapsedHit(LangModel model, String typed, String clean, String collapsed,
                                          Map<String, Integer> biBoostMap, Map<String, ScoredCandidate> candMap) {
        if (collapsed.equals(clean)) return;
        Integer id = model.cleanIndex.get(collapsed);
        if (id != null) {
            String w = model.words[id];
            String fmt = matchCase(typed, w, model.isFa);
            int uni = model.scores[id];
            int bi = lookupContextBoost(biBoostMap, w, model.isFa);
            float score = 260f + uni * 0.45f + bi * 0.45f;
            addCandidate(candMap, new ScoredCandidate(fmt, score, 0.34f, uni, true, false, false, bi > 0));
        }
    }

    private static void collectSymSpellCandidates(LangModel model, String typed, String norm, String clean,
                                                  boolean hasPrefixHits,
                                                  Map<String, Integer> biBoostMap,
                                                  Map<String, ScoredCandidate> candMap) {
        int len = clean.length();
        float maxSpatialCost = len <= 3 ? 0.96f : (len <= 5 ? 1.45f : 1.85f);
        HashSet<Integer> seenIds = new HashSet<>(64);

        // 1. typed itself is a delete-1 of a dictionary word (missing 1 letter, e.g. "helo" -> "hello", "سلم" -> "سلام")
        int[] missingLetterHits = model.deleteIndex.get(clean);
        if (missingLetterHits != null) {
            for (int id : missingLetterHits) seenIds.add(id);
        }

        // 2. Delete 1 char from typed:
        //    - hit in cleanIndex => extra letter pressed (e.g. "helllo" -> "hello")
        //    - hit in deleteIndex => 1 substitution or 1 adjacent transposition!
        if (len >= 3) {
            for (int i = 0; i < len; i++) {
                String del1 = deleteCharAt(clean, i);
                Integer exactDel = model.cleanIndex.get(del1);
                if (exactDel != null) seenIds.add(exactDel);
                int[] subHits = model.deleteIndex.get(del1);
                if (subHits != null) {
                    for (int id : subHits) seenIds.add(id);
                }
            }
        }

        // 3. Adjacent character transposition check directly in cleanIndex (fast & catches 2-char swaps even beyond top 18k)
        for (int i = 0; i < len - 1; i++) {
            if (clean.charAt(i) == clean.charAt(i + 1)) continue;
            char[] arr = clean.toCharArray();
            char tmp = arr[i];
            arr[i] = arr[i + 1];
            arr[i + 1] = tmp;
            Integer tId = model.cleanIndex.get(new String(arr));
            if (tId != null) seenIds.add(tId);
        }

        // 4. For longer words (len >= 5) with very few edit-1 hits, check bounded delete-2 lookups
        if (len >= 5 && len <= 14 && seenIds.size() < 4) {
            int checks = 0;
            for (int i = 0; i < len && checks < 45; i++) {
                String del1 = deleteCharAt(clean, i);
                for (int j = i; j < del1.length() && checks < 45; j++) {
                    String del2 = deleteCharAt(del1, j);
                    checks++;
                    Integer d2Exact = model.cleanIndex.get(del2);
                    if (d2Exact != null) seenIds.add(d2Exact);
                    int[] d2Hits = model.deleteIndex.get(del2);
                    if (d2Hits != null) {
                        for (int k = 0; k < Math.min(2, d2Hits.length); k++) seenIds.add(d2Hits[k]);
                    }
                }
            }
        }

        // Score all candidate IDs using Spatial Weighted Damerau-Levenshtein + Language Model prior
        for (int id : seenIds) {
            String w = model.words[id];
            String wNorm = normalizeForLang(w, model.isFa);
            if (wNorm.equals(norm)) continue;
            String wClean = model.isFa ? PersianMorphology.stripZwnj(wNorm) : wNorm;
            if (Math.abs(wClean.length() - len) > 2) continue;

            float cost = SpatialKeyboardModel.weightedEditDistance(clean, wClean, model.lang, maxSpatialCost);
            if (cost > maxSpatialCost) continue;

            int uni = model.scores[id];
            int bi = lookupContextBoost(biBoostMap, w, model.isFa);
            String fmt = matchCase(typed, w, model.isFa);

            // Bonus when first character matches (typos rarely happen on the very first char unless adjacent)
            float firstCharBonus = (clean.charAt(0) == wClean.charAt(0)) ? 18f : 0f;
            // When user is actively typing a valid word prefix (e.g. "برن" -> "برنامه", "دانشگ" -> "دانشگاه"),
            // don't let shorter/truncated fuzzy hits ("دانش", "می") overshadow real prefix completions!
            float prefixDamp = 0f;
            if (hasPrefixHits) {
                prefixDamp = (wClean.length() < len) ? 62f : 26f;
            }
            float score = 180f + uni * 0.50f + bi * 0.55f + firstCharBonus - cost * 96f - prefixDamp;
            addCandidate(candMap, new ScoredCandidate(fmt, score, cost, uni, false, false, false, bi > 0));
        }
    }

    private static void checkTwoWordSplit(LangModel model, String typed, String clean,
                                          Map<String, Integer> biBoostMap,
                                          Map<String, ScoredCandidate> candMap) {
        int len = clean.length();
        float bestSplitScore = -1f;
        String bestSplitStr = null;
        int bestMinUni = 0;
        boolean bestHasBi = false;

        for (int i = 2; i <= len - 2; i++) {
            String left = clean.substring(0, i);
            String right = clean.substring(i);
            Integer lid = model.cleanIndex.get(left);
            Integer rid = model.cleanIndex.get(right);
            if (lid == null || rid == null) continue;
            int ls = model.scores[lid];
            int rs = model.scores[rid];
            if (ls < 130 || rs < 130) continue;

            String lw = model.words[lid];
            String rw = model.words[rid];

            // Check if (lw, rw) is a real bigram!
            int pairBi = 0;
            BigramEntry[] bList = model.bigrams.get(normalizeForLang(lw, model.isFa));
            if (bList == null && model.isFa) bList = model.bigrams.get(left);
            if (bList != null) {
                for (BigramEntry be : bList) {
                    String bn = model.isFa ? PersianMorphology.stripZwnj(normalizeForLang(be.word, true)) : be.word.toLowerCase(Locale.US);
                    if (bn.equals(right)) {
                        pairBi = be.score;
                        break;
                    }
                }
            }

            if (pairBi == 0 && (ls < 165 || rs < 165)) continue;

            int ctxBi = lookupContextBoost(biBoostMap, lw, model.isFa);
            float splitScore = 165f + (ls + rs) * 0.25f + pairBi * 0.45f + ctxBi * 0.20f;
            if (splitScore > bestSplitScore) {
                bestSplitScore = splitScore;
                bestSplitStr = matchCase(typed, lw, model.isFa) + " " + rw;
                bestMinUni = Math.min(ls, rs);
                bestHasBi = pairBi > 0;
            }
        }

        if (bestSplitStr != null) {
            addCandidate(candMap, new ScoredCandidate(bestSplitStr, bestSplitScore,
                    bestHasBi ? 0.55f : 0.85f, bestMinUni, false, false, true, bestHasBi));
        }
    }

    private static boolean isKnownValidWord(LangModel model, String typed, String norm, String clean, String lang) {
        if (model.exactIndex.containsKey(norm)) return true;
        if (model.isFa && model.cleanIndex.containsKey(clean)) return true;
        synchronized (PERSONAL_LOCK) {
            LinkedHashMap<String, Integer> uMap = PERSONAL_UNI.get(lang);
            if (uMap != null && (uMap.containsKey(norm) || uMap.containsKey(typed) || uMap.containsKey(clean))) {
                return true;
            }
        }
        if (model.isFa && PersianMorphology.isMorphologicallyValid(typed, model.cleanVocab)) {
            return true;
        }
        return false;
    }

    private static boolean isRejectedByUser(String typed, String norm, String lang) {
        synchronized (PERSONAL_LOCK) {
            Set<String> rej = REJECTED_AUTOCORRECT.get(lang);
            return rej != null && (rej.contains(norm) || rej.contains(typed));
        }
    }

    private static String decideAutoCorrection(LangModel model, String typed, String norm, String clean,
                                               boolean exactValid, List<ScoredCandidate> ranked, String lang) {
        if (ranked.isEmpty() || shouldSkipAutoCorrect(typed, model.isFa)) return null;
        if (isRejectedByUser(typed, norm, lang)) return null;

        ScoredCandidate top = ranked.get(0);

        // 1. Direct unambiguous contraction / typo override (e.g. "dont" -> "don't", "im" -> "I'm", "سلم" -> "سلام")
        if (top.isDirectTypo && !top.word.equals(typed)) {
            return top.word;
        }

        // 2. Never auto-replace an already valid dictionary, personal, or morphologically valid word
        //    (except unambiguous Persian ZWNJ repair when user typed e.g. "میفرستم" -> "می‌فرستم" if not in exactIndex)
        if (exactValid) {
            // Special case: English standalone "i" -> "I" handled above via DIRECT_EN_TYPOS
            return null;
        }

        // 3. Never auto-replace with a longer prefix completion (prefix completion should be tapped, not forced on space!)
        if (top.isPrefix) {
            // Check if there is a non-prefix fuzzy typo candidate just behind
            for (ScoredCandidate sc : ranked) {
                if (!sc.isPrefix && !sc.word.equals(typed)) {
                    top = sc;
                    break;
                }
            }
            if (top.isPrefix) return null;
        }

        // 4. Two-word missing space split: only auto-commit when bigram-backed & both words high frequency
        if (top.isSplit) {
            if (top.hasBigram && top.unigramScore >= 145) return top.word;
            return null;
        }

        // 5. Spatial typo autocorrect calibration (high precision, avoids false positives on names/slang)
        int len = clean.length();
        if (len <= 2) return null;

        float maxAutoCost;
        int minUni;
        if (len == 3) {
            maxAutoCost = 0.56f; // Only very close adjacent-key typo or transposition (e.g. "teh", "سلم")
            minUni = 170;
        } else if (len == 4) {
            maxAutoCost = 0.88f;
            minUni = 135;
        } else {
            maxAutoCost = 1.28f;
            minUni = 105;
        }

        if (top.editCost <= maxAutoCost && (top.unigramScore >= minUni || top.hasBigram)) {
            // Ensure reasonable confidence margin if there's an equally close competing fuzzy candidate
            if (ranked.size() >= 2) {
                ScoredCandidate second = ranked.get(1);
                if (!second.isPrefix && second.editCost <= top.editCost + 0.08f
                        && (top.score - second.score) < 6f && !top.hasBigram) {
                    // Ambiguous tie between two equally likely non-contextual words -> show in bar, don't force
                    if (top.unigramScore < 165) return null;
                }
            }
            return top.word;
        }

        return null;
    }

    private static List<String> predictNextWords(LangModel model, String p2Norm, String p1Norm) {
        List<String> out = new ArrayList<>(3);
        if (p1Norm == null || p1Norm.isEmpty()) {
            return out;
        }

        // 1. Personal Trigrams (prev2 + prev1 -> next)
        synchronized (PERSONAL_LOCK) {
            if (p2Norm != null && !p2Norm.isEmpty()) {
                LinkedHashMap<String, List<String>> tri = PERSONAL_TRI.get(model.lang);
                if (tri != null) {
                    List<String> lst = tri.get(p2Norm + " " + p1Norm);
                    if (lst != null) {
                        for (String w : lst) {
                            if (!out.contains(w)) out.add(w);
                            if (out.size() >= 3) return out;
                        }
                    }
                }
            }

            // 2. Personal Bigrams (prev1 -> next)
            LinkedHashMap<String, List<String>> bi = PERSONAL_BI.get(model.lang);
            if (bi != null) {
                List<String> lst = bi.get(p1Norm);
                if (lst != null) {
                    for (String w : lst) {
                        if (!out.contains(w)) out.add(w);
                        if (out.size() >= 3) return out;
                    }
                }
            }
        }

        // 3. Statistical Corpus Bigrams (9,000+ contexts!)
        BigramEntry[] bList = model.bigrams.get(p1Norm);
        if (bList == null && model.isFa) bList = model.bigrams.get(PersianMorphology.stripZwnj(p1Norm));
        if (bList != null) {
            for (BigramEntry be : bList) {
                if (!out.contains(be.word)) out.add(be.word);
                if (out.size() >= 3) return out;
            }
        }

        return out;
    }

    // ==================== CONTEXT-AWARE SWIPE DECODER ====================

    public static List<String> matchSwipe(Context ctx, String rawPath, String prevWord, String langCode) {
        List<String> out = new ArrayList<>(3);
        if (rawPath == null || rawPath.length() < 2) return out;
        String lang = normalizeLang(langCode);
        boolean isFa = "fa".equals(lang);
        if (ctx != null) ensureLoadedAsync(ctx, lang);
        LangModel model = MODELS.get(lang);
        if (model == null) return WordEngine.legacyFallbackSwipe(rawPath, isFa);

        String path = normalizeForLang(rawPath, isFa);
        if (isFa) path = PersianMorphology.stripZwnj(path);
        if (path.length() < 2) return out;

        char firstC = path.charAt(0);
        char lastC = path.charAt(path.length() - 1);
        String p1Norm = prevWord != null ? normalizeForLang(stripEdgePunct(prevWord.trim()), isFa) : "";
        Map<String, Integer> biBoost = buildContextBoostMap(model, "", p1Norm);

        // Collect candidate word IDs from firstC bucket and second-char bucket (if user started slightly off)
        ArrayList<int[]> buckets = new ArrayList<>(3);
        int[] b0 = model.swipeBuckets.get(firstC);
        if (b0 != null) buckets.add(b0);
        if (path.length() >= 3 && path.charAt(1) != firstC) {
            int[] b1 = model.swipeBuckets.get(path.charAt(1));
            if (b1 != null) buckets.add(b1);
        }

        String best1 = null, best2 = null, best3 = null;
        float s1 = -9999f, s2 = -9999f, s3 = -9999f;

        for (int[] bucket : buckets) {
            for (int id : bucket) {
                String cand = model.words[id];
                String cNorm = normalizeForLang(cand, isFa);
                if (isFa) cNorm = PersianMorphology.stripZwnj(cNorm);
                int len = cNorm.length();
                if (len < 2 || len > path.length() + 4) continue;

                char cFirst = cNorm.charAt(0);
                char cLast = cNorm.charAt(len - 1);
                boolean startExact = (cFirst == firstC);
                boolean endExact = (cLast == lastC);
                boolean startNear = startExact || SpatialKeyboardModel.areKeysAdjacent(cFirst, firstC, lang)
                        || (path.length() >= 2 && cFirst == path.charAt(1));
                boolean endNear = endExact || SpatialKeyboardModel.areKeysAdjacent(cLast, lastC, lang)
                        || (path.length() >= 2 && cLast == path.charAt(path.length() - 2));
                if (!startNear || !endNear) continue;

                // Ordered subsequence match with spatial adjacency tolerance
                int pi = 0;
                int exactMatched = 0;
                int nearMatched = 0;
                for (int ci = 0; ci < len; ci++) {
                    char target = cNorm.charAt(ci);
                    int found = path.indexOf(target, pi);
                    if (found >= 0) {
                        exactMatched++;
                        pi = found + 1;
                    } else if (pi < path.length()) {
                        // Look for spatially adjacent key within next 4 path steps
                        int limit = Math.min(path.length(), pi + 4);
                        for (int k = pi; k < limit; k++) {
                            if (SpatialKeyboardModel.areKeysAdjacent(target, path.charAt(k), lang)) {
                                nearMatched++;
                                pi = k + 1;
                                break;
                            }
                        }
                    }
                }
                float coverage = (exactMatched + nearMatched * 0.72f) / (float) len;
                if (coverage < 0.74f) continue;

                int uni = model.scores[id];
                int bi = lookupContextBoost(biBoost, cand, isFa);
                float score = exactMatched * 32f + nearMatched * 18f + uni * 0.35f + bi * 0.45f;
                if (startExact) score += 48f;
                if (endExact) score += 48f;
                if (exactMatched == len) score += Math.min(len, 5) * 12f;
                score -= Math.abs(path.length() - len) * 8.5f;
                score -= (len - exactMatched - nearMatched) * 38f;

                if (cand.equals(best1) || cand.equals(best2) || cand.equals(best3)) continue;
                if (score > s1) {
                    best3 = best2; s3 = s2;
                    best2 = best1; s2 = s1;
                    best1 = cand; s1 = score;
                } else if (score > s2) {
                    best3 = best2; s3 = s2;
                    best2 = cand; s2 = score;
                } else if (score > s3) {
                    best3 = cand; s3 = score;
                }
            }
        }

        if (best1 != null) out.add(best1);
        if (best2 != null) out.add(best2);
        if (best3 != null) out.add(best3);
        return out;
    }

    // ==================== PERSONAL ADAPTIVE MEMORY ====================

    public static void ensurePersonalLoadedAsync(Context ctx) {
        if (personalLoaded || ctx == null) return;
        final Context appCtx = ctx.getApplicationContext();
        IO_EXEC.execute(() -> loadPersonalSync(appCtx));
    }

    private static void loadPersonalSync(Context ctx) {
        if (personalLoaded || ctx == null) return;
        File f = new File(ctx.getFilesDir(), PERSONAL_FILE);
        synchronized (PERSONAL_LOCK) {
            if (personalLoaded) return;
            personalLoaded = true;
            if (!f.exists()) return;
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8), 8192)) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.length() < 4) continue;
                    char type = line.charAt(0);
                    String[] parts = line.substring(2).split("\t");
                    if (type == 'U' && parts.length >= 3) {
                        String lang = parts[0];
                        String w = parts[1];
                        int cnt = Integer.parseInt(parts[2]);
                        getOrCreateMap(PERSONAL_UNI, lang).put(w, cnt);
                    } else if (type == 'B' && parts.length >= 3) {
                        String lang = parts[0];
                        String p1 = parts[1];
                        List<String> list = new ArrayList<>(Arrays.asList(parts[2].split(",")));
                        getOrCreateListMap(PERSONAL_BI, lang).put(p1, list);
                    } else if (type == 'T' && parts.length >= 3) {
                        String lang = parts[0];
                        String p21 = parts[1];
                        List<String> list = new ArrayList<>(Arrays.asList(parts[2].split(",")));
                        getOrCreateListMap(PERSONAL_TRI, lang).put(p21, list);
                    } else if (type == 'R' && parts.length >= 2) {
                        String lang = parts[0];
                        getOrCreateSet(REJECTED_AUTOCORRECT, lang).add(parts[1]);
                    }
                }
            } catch (Throwable ignored) {}
        }
    }

    public static void learn(Context ctx, String prev2, String prev1, String word, String langCode) {
        if (word == null) return;
        String lang = normalizeLang(langCode);
        boolean isFa = "fa".equals(lang);
        String w = stripEdgePunct(word.trim());
        if (w.length() < 2 || w.length() > 28 || shouldSkipAutoCorrect(w, isFa)) return;
        if (isFa) w = PersianMorphology.normalize(w);
        String wKey = isFa ? w : w.toLowerCase(Locale.US);

        String p1 = prev1 != null ? stripEdgePunct(prev1.trim()) : "";
        String p2 = prev2 != null ? stripEdgePunct(prev2.trim()) : "";
        String p1Key = p1.isEmpty() ? "" : normalizeForLang(p1, isFa);
        String p2Key = p2.isEmpty() ? "" : normalizeForLang(p2, isFa);

        boolean shouldFlush = false;
        synchronized (PERSONAL_LOCK) {
            LinkedHashMap<String, Integer> uMap = getOrCreateMap(PERSONAL_UNI, lang);
            Integer old = uMap.remove(wKey); // Move to most-recent end (LRU)
            uMap.put(wKey, old == null ? 1 : Math.min(999, old + 1));
            trimLru(uMap, 3500);

            if (!p1Key.isEmpty() && p1Key.length() <= 24 && !p1Key.equals(wKey)) {
                LinkedHashMap<String, List<String>> bMap = getOrCreateListMap(PERSONAL_BI, lang);
                List<String> list = bMap.remove(p1Key);
                if (list == null) list = new ArrayList<>(4);
                list.remove(w);
                list.add(0, w);
                while (list.size() > 4) list.remove(list.size() - 1);
                bMap.put(p1Key, list);
                trimLru(bMap, 5000);

                if (!p2Key.isEmpty() && p2Key.length() <= 24) {
                    String triKey = p2Key + " " + p1Key;
                    LinkedHashMap<String, List<String>> tMap = getOrCreateListMap(PERSONAL_TRI, lang);
                    List<String> tList = tMap.remove(triKey);
                    if (tList == null) tList = new ArrayList<>(3);
                    tList.remove(w);
                    tList.add(0, w);
                    while (tList.size() > 3) tList.remove(tList.size() - 1);
                    tMap.put(triKey, tList);
                    trimLru(tMap, 3000);
                }
            }

            dirtyWriteCounter++;
            if (dirtyWriteCounter >= 4) {
                dirtyWriteCounter = 0;
                shouldFlush = true;
            }
        }

        if (shouldFlush && ctx != null) {
            flushPersonalAsync(ctx);
        }
    }

    /**
     * Records that the user undid an autocorrection or tapped the verbatim word pill,
     * so the engine learns to respect this word and not autocorrect it again.
     */
    public static void recordAutocorrectRejection(Context ctx, String typedWord, String langCode) {
        if (typedWord == null || typedWord.trim().isEmpty()) return;
        String lang = normalizeLang(langCode);
        boolean isFa = "fa".equals(lang);
        String w = stripEdgePunct(typedWord.trim());
        if (w.length() < 2 || w.length() > 28) return;
        String norm = normalizeForLang(w, isFa);

        synchronized (PERSONAL_LOCK) {
            Set<String> rej = getOrCreateSet(REJECTED_AUTOCORRECT, lang);
            rej.add(norm);
            if (rej.size() > 800) {
                rej.iterator().next();
            }
            LinkedHashMap<String, Integer> uMap = getOrCreateMap(PERSONAL_UNI, lang);
            uMap.put(norm, Math.max(2, uMap.getOrDefault(norm, 0) + 2));
        }
        if (ctx != null) flushPersonalAsync(ctx);
    }

    public static void flushPersonalAsync(Context ctx) {
        if (ctx == null) return;
        final Context appCtx = ctx.getApplicationContext();
        IO_EXEC.execute(() -> savePersonalSync(appCtx));
    }

    private static void savePersonalSync(Context ctx) {
        if (ctx == null) return;
        StringBuilder sb = new StringBuilder(8192);
        synchronized (PERSONAL_LOCK) {
            for (Map.Entry<String, LinkedHashMap<String, Integer>> langEn : PERSONAL_UNI.entrySet()) {
                String lang = langEn.getKey();
                for (Map.Entry<String, Integer> en : langEn.getValue().entrySet()) {
                    sb.append("U\t").append(lang).append('\t').append(en.getKey()).append('\t').append(en.getValue()).append('\n');
                }
            }
            for (Map.Entry<String, LinkedHashMap<String, List<String>>> langEn : PERSONAL_BI.entrySet()) {
                String lang = langEn.getKey();
                for (Map.Entry<String, List<String>> en : langEn.getValue().entrySet()) {
                    sb.append("B\t").append(lang).append('\t').append(en.getKey()).append('\t');
                    appendJoined(sb, en.getValue());
                    sb.append('\n');
                }
            }
            for (Map.Entry<String, LinkedHashMap<String, List<String>>> langEn : PERSONAL_TRI.entrySet()) {
                String lang = langEn.getKey();
                for (Map.Entry<String, List<String>> en : langEn.getValue().entrySet()) {
                    sb.append("T\t").append(lang).append('\t').append(en.getKey()).append('\t');
                    appendJoined(sb, en.getValue());
                    sb.append('\n');
                }
            }
            for (Map.Entry<String, Set<String>> langEn : REJECTED_AUTOCORRECT.entrySet()) {
                String lang = langEn.getKey();
                for (String r : langEn.getValue()) {
                    sb.append("R\t").append(lang).append('\t').append(r).append('\n');
                }
            }
        }

        File tmp = new File(ctx.getFilesDir(), PERSONAL_FILE + ".tmp");
        File dest = new File(ctx.getFilesDir(), PERSONAL_FILE);
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8), 8192)) {
            bw.write(sb.toString());
            bw.flush();
        } catch (Throwable ignored) {
            return;
        }
        try {
            if (dest.exists()) dest.delete();
            tmp.renameTo(dest);
        } catch (Throwable ignored) {}
    }

    private static void appendJoined(StringBuilder sb, List<String> vals) {
        for (int i = 0; i < vals.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(vals.get(i));
        }
    }

    private static LinkedHashMap<String, Integer> getOrCreateMap(Map<String, LinkedHashMap<String, Integer>> m, String lang) {
        LinkedHashMap<String, Integer> v = m.get(lang);
        if (v == null) {
            v = new LinkedHashMap<>();
            m.put(lang, v);
        }
        return v;
    }

    private static LinkedHashMap<String, List<String>> getOrCreateListMap(Map<String, LinkedHashMap<String, List<String>>> m, String lang) {
        LinkedHashMap<String, List<String>> v = m.get(lang);
        if (v == null) {
            v = new LinkedHashMap<>();
            m.put(lang, v);
        }
        return v;
    }

    private static Set<String> getOrCreateSet(Map<String, Set<String>> m, String lang) {
        Set<String> v = m.get(lang);
        if (v == null) {
            v = new HashSet<>();
            m.put(lang, v);
        }
        return v;
    }

    private static <K, V> void trimLru(LinkedHashMap<K, V> map, int maxSize) {
        while (map.size() > maxSize) {
            K first = map.keySet().iterator().next();
            map.remove(first);
        }
    }

    public static void clearPersonalMemoryForTests() {
        synchronized (PERSONAL_LOCK) {
            PERSONAL_UNI.clear();
            PERSONAL_BI.clear();
            PERSONAL_TRI.clear();
            REJECTED_AUTOCORRECT.clear();
            dirtyWriteCounter = 0;
        }
    }

    public static String exportPersonalMemory(Context ctx) {
        if (ctx == null) return "";
        if (!personalLoaded) loadPersonalSync(ctx.getApplicationContext());
        StringBuilder sb = new StringBuilder(4096);
        synchronized (PERSONAL_LOCK) {
            for (Map.Entry<String, LinkedHashMap<String, Integer>> langEn : PERSONAL_UNI.entrySet()) {
                String lang = langEn.getKey();
                for (Map.Entry<String, Integer> en : langEn.getValue().entrySet()) {
                    sb.append("U\t").append(lang).append('\t').append(en.getKey()).append('\t').append(en.getValue()).append('\n');
                }
            }
            for (Map.Entry<String, LinkedHashMap<String, List<String>>> langEn : PERSONAL_BI.entrySet()) {
                String lang = langEn.getKey();
                for (Map.Entry<String, List<String>> en : langEn.getValue().entrySet()) {
                    sb.append("B\t").append(lang).append('\t').append(en.getKey()).append('\t');
                    appendJoined(sb, en.getValue());
                    sb.append('\n');
                }
            }
            for (Map.Entry<String, LinkedHashMap<String, List<String>>> langEn : PERSONAL_TRI.entrySet()) {
                String lang = langEn.getKey();
                for (Map.Entry<String, List<String>> en : langEn.getValue().entrySet()) {
                    sb.append("T\t").append(lang).append('\t').append(en.getKey()).append('\t');
                    appendJoined(sb, en.getValue());
                    sb.append('\n');
                }
            }
            for (Map.Entry<String, Set<String>> langEn : REJECTED_AUTOCORRECT.entrySet()) {
                String lang = langEn.getKey();
                for (String r : langEn.getValue()) {
                    sb.append("R\t").append(lang).append('\t').append(r).append('\n');
                }
            }
        }
        return sb.toString();
    }

    public static void importPersonalMemory(Context ctx, String raw) {
        if (ctx == null || raw == null) return;
        synchronized (PERSONAL_LOCK) {
            PERSONAL_UNI.clear();
            PERSONAL_BI.clear();
            PERSONAL_TRI.clear();
            REJECTED_AUTOCORRECT.clear();
            personalLoaded = true;
            String[] lines = raw.split("\n");
            for (String line : lines) {
                if (line.length() < 4) continue;
                char type = line.charAt(0);
                String[] parts = line.substring(2).split("\t");
                try {
                    if (type == 'U' && parts.length >= 3) {
                        getOrCreateMap(PERSONAL_UNI, parts[0]).put(parts[1], Integer.parseInt(parts[2]));
                    } else if (type == 'B' && parts.length >= 3) {
                        getOrCreateListMap(PERSONAL_BI, parts[0]).put(parts[1], new ArrayList<>(Arrays.asList(parts[2].split(","))));
                    } else if (type == 'T' && parts.length >= 3) {
                        getOrCreateListMap(PERSONAL_TRI, parts[0]).put(parts[1], new ArrayList<>(Arrays.asList(parts[2].split(","))));
                    } else if (type == 'R' && parts.length >= 2) {
                        getOrCreateSet(REJECTED_AUTOCORRECT, parts[0]).add(parts[1]);
                    }
                } catch (Throwable ignored) {}
            }
        }
        savePersonalSync(ctx.getApplicationContext());
    }

    public static void clearAllPersonalMemory(Context ctx) {
        synchronized (PERSONAL_LOCK) {
            PERSONAL_UNI.clear();
            PERSONAL_BI.clear();
            PERSONAL_TRI.clear();
            REJECTED_AUTOCORRECT.clear();
            personalLoaded = true;
            dirtyWriteCounter = 0;
        }
        if (ctx != null) {
            try {
                File f = new File(ctx.getApplicationContext().getFilesDir(), PERSONAL_FILE);
                if (f.exists()) f.delete();
            } catch (Throwable ignored) {}
        }
    }
}
