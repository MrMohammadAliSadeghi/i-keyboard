package com.ios27.liquidkeyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Real-time Persian morphological analyzer, ZWNJ fixer, and dynamic inflection generator.
 * Prevents false autocorrections on productive Persian inflections (e.g. "گوشیتون", "برنامه‌هاش",
 * "می‌فرستادیم") and dynamically suggests proper ZWNJ / inflected forms beyond any fixed wordlist.
 */
public final class PersianMorphology {

    private static final String ZWNJ = "\u200c";

    // Common Persian suffixes ordered longest-first
    private static final String[] SUFFIXES_ZWNJ = {
        "هایشان", "هایتان", "هایمان", "هاشون", "هاتون", "هامون",
        "هایی", "هایش", "هایت", "هایم", "هاش", "هات", "هام",
        "های", "ها", "ترین", "تره", "تری", "تر"
    };

    private static final String[] SUFFIXES_ATTACHED = {
        "هایشان", "هایتان", "هایمان", "هاشون", "هاتون", "هامون",
        "هایی", "هایش", "هایت", "هایم", "هاش", "هات", "هام",
        "های", "ها", "ترین", "تر",
        "شان", "تان", "مان", "شون", "تون", "مون",
        "اش", "ات", "ام", "ایم", "اید", "اند",
        "شو", "تو", "مو", "رو",
        "ش", "ت", "م", "ی", "ه", "ای", "ان"
    };

    private static final String[] VERB_ENDINGS = {
        "ند", "ید", "یم", "م", "ی", "د", "ه", "ن", "ش", "ت", "مش", "تش", "ش"
    };

    // Common Persian words that legitimately start with "می" or "نمی" as part of the root (NOT verb prefix)
    private static final String[] MI_ROOT_EXCEPTIONS = {
        "میان", "میدان", "میوه", "میز", "میل", "میلاد", "میلیون", "میلیارد", "میهمان",
        "میراث", "میزان", "میکروفون", "میلی", "میهن", "میخ", "میرزا", "میثاق", "میترا",
        "میمون", "میش", "مین", "مینا", "مینو", "میعاد", "میانه", "میانگین", "میزبان",
        "نمیک", "نمین"
    };

    // Words that naturally join with "تر"/"ترین" without ZWNJ
    private static final String[] NO_ZWNJ_COMP = {
        "بهتر", "بهترین", "بدتر", "بدترین", "بیشتر", "بیشترین", "کمتر", "کمترین",
        "بزرگتر", "بزرگترین", "کوچکتر", "کوچکترین", "بالاتر", "بالاترین", "پایینتر",
        "سریعتر", "راحتتر", "زودتر", "دیرتر", "نزدیکتر", "دورتر", "خوبتر"
    };

    public static String normalize(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case 'ي':
                case 'ى':
                    sb.append('ی');
                    break;
                case 'ك':
                    sb.append('ک');
                    break;
                case 'ة':
                case 'ۀ':
                    sb.append('ه');
                    break;
                case 'أ':
                case 'إ':
                case 'ٱ':
                    sb.append('ا');
                    break;
                case 'ؤ':
                    sb.append('و');
                    break;
                case 'ـ':
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String stripZwnj(String s) {
        if (s == null || s.indexOf('\u200c') < 0) return s == null ? "" : s;
        return s.replace(ZWNJ, "");
    }

    private static boolean isMiRootException(String wordNoZwnj) {
        for (String ex : MI_ROOT_EXCEPTIONS) {
            if (wordNoZwnj.startsWith(ex)) return true;
        }
        return false;
    }

    /**
     * Checks whether a Persian word is morphologically valid by decomposing
     * productive prefixes (می/نمی/ب/ن/بی/نا) and suffixes (ها/تر/ترین/ام/مون/تون/شون/...)
     * against the known vocabulary.
     */
    public static boolean isMorphologicallyValid(String word, Set<String> vocabNoZwnj) {
        if (word == null || word.length() < 3 || vocabNoZwnj == null || vocabNoZwnj.isEmpty()) {
            return false;
        }
        String norm = normalize(word);
        String clean = stripZwnj(norm);
        if (vocabNoZwnj.contains(clean)) return true;

        // 1. Check ZWNJ-separated compound parts (e.g. "برنامه‌ریزی", "خوش‌حال", "کتاب‌فروشی")
        int zIdx = norm.indexOf('\u200c');
        if (zIdx > 0 && zIdx < norm.length() - 1) {
            String left = stripZwnj(norm.substring(0, zIdx));
            String right = stripZwnj(norm.substring(zIdx + 1));
            if (left.length() >= 2 && right.length() >= 2) {
                if ((left.equals("می") || left.equals("نمی") || left.equals("بی") || left.equals("هم") || left.equals("نا"))
                        && (vocabNoZwnj.contains(right) || hasValidStemWithSuffix(right, vocabNoZwnj))) {
                    return true;
                }
                if (vocabNoZwnj.contains(left) && isKnownSuffix(right)) {
                    return true;
                }
                if (vocabNoZwnj.contains(left) && vocabNoZwnj.contains(right)) {
                    return true;
                }
            }
        }

        // 2. Check verb prefix می / نمی + known stem (with or without object enclitic)
        if (!isMiRootException(clean)) {
            if (clean.startsWith("نمی") && clean.length() >= 5) {
                String rest = clean.substring(3);
                if (isKnownVerbForm(rest, vocabNoZwnj)) return true;
            } else if (clean.startsWith("می") && clean.length() >= 4) {
                String rest = clean.substring(2);
                if (isKnownVerbForm(rest, vocabNoZwnj)) return true;
            }
        }

        // 3. Check noun/adj stem + productive suffix
        if (hasValidStemWithSuffix(clean, vocabNoZwnj)) return true;

        // 4. Check negative/imperative prefix ب / ن / بی / نا + known word
        if ((clean.startsWith("بی") || clean.startsWith("نا")) && clean.length() >= 4) {
            String rest = clean.substring(2);
            if (vocabNoZwnj.contains(rest) || hasValidStemWithSuffix(rest, vocabNoZwnj)) return true;
        }

        return false;
    }

    private static boolean isKnownSuffix(String s) {
        for (String suf : SUFFIXES_ATTACHED) {
            if (suf.equals(s)) return true;
        }
        return false;
    }

    private static boolean hasValidStemWithSuffix(String clean, Set<String> vocabNoZwnj) {
        for (String suf : SUFFIXES_ATTACHED) {
            if (clean.length() > suf.length() + 1 && clean.endsWith(suf)) {
                String stem = clean.substring(0, clean.length() - suf.length());
                if (stem.length() >= 2 && vocabNoZwnj.contains(stem)) {
                    return true;
                }
                // Colloquial e-dropping or ی-insertion before suffix (e.g. خونمون -> خونه + مون, ماشینام -> ماشین + هام)
                if (stem.length() >= 2 && vocabNoZwnj.contains(stem + "ه")) {
                    return true;
                }
                if (stem.length() >= 3 && stem.endsWith("ی") && vocabNoZwnj.contains(stem.substring(0, stem.length() - 1))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isKnownVerbForm(String rest, Set<String> vocabNoZwnj) {
        if (vocabNoZwnj.contains(rest) || vocabNoZwnj.contains("می" + rest)) return true;
        for (String end : VERB_ENDINGS) {
            if (rest.length() > end.length() + 1 && rest.endsWith(end)) {
                String stem = rest.substring(0, rest.length() - end.length());
                if (vocabNoZwnj.contains("می" + stem + "م")
                        || vocabNoZwnj.contains("می" + stem + "د")
                        || vocabNoZwnj.contains("ب" + stem)
                        || vocabNoZwnj.contains(stem)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Suggests a clean ZWNJ-repaired form for a typed Persian word if appropriate
     * (e.g. "میفرستم" -> "می‌فرستم", "کتابها" -> "کتاب‌ها", "خفنتر" -> "خفن‌تر").
     * Returns null if no repair applies or the word already contains ZWNJ.
     */
    public static String repairZwnj(String word, Set<String> vocabNoZwnj) {
        if (word == null || word.length() < 4 || word.indexOf('\u200c') >= 0) return null;
        String clean = normalize(word);

        // 1. Verb prefix می / نمی
        if (!isMiRootException(clean)) {
            if (clean.startsWith("نمی") && clean.length() >= 5) {
                String rest = clean.substring(3);
                if (isKnownVerbForm(rest, vocabNoZwnj)) {
                    return "نمی" + ZWNJ + rest;
                }
            } else if (clean.startsWith("می") && clean.length() >= 4) {
                String rest = clean.substring(2);
                if (isKnownVerbForm(rest, vocabNoZwnj)) {
                    return "می" + ZWNJ + rest;
                }
            }
        }

        // 2. Productive ZWNJ suffixes: ها / های / هایی / تر / ترین
        for (String noZ : NO_ZWNJ_COMP) {
            if (clean.equals(noZ)) return null;
        }
        for (String suf : SUFFIXES_ZWNJ) {
            if (clean.length() >= suf.length() + 3 && clean.endsWith(suf)) {
                String stem = clean.substring(0, clean.length() - suf.length());
                if (vocabNoZwnj.contains(stem)) {
                    return stem + ZWNJ + suf;
                }
            }
        }
        return null;
    }

    /**
     * Dynamically generates inflected Persian completions when the user has typed
     * a known stem + partial suffix (e.g. "برنامه‌ه" -> "برنامه‌ها", "برنامه‌های", "برنامه‌هایی").
     */
    public static List<String> generateDynamicCompletions(String typed, Set<String> vocabNoZwnj) {
        List<String> out = new ArrayList<>();
        if (typed == null || typed.length() < 3) return out;
        String norm = normalize(typed);

        // Case A: User typed stem + ZWNJ + partial suffix (e.g. "کتاب‌ه" or "خفن‌ت")
        int zIdx = norm.lastIndexOf('\u200c');
        if (zIdx >= 2) {
            String stem = stripZwnj(norm.substring(0, zIdx));
            String partial = norm.substring(zIdx + 1);
            if (stem.equals("می") || stem.equals("نمی")) {
                return out; // Handled by trie prefix search directly
            }
            if (vocabNoZwnj.contains(stem)) {
                String[] commonSuf = {"ها", "های", "هایی", "تر", "ترین", "ام", "ای", "اش", "ایم", "اید", "اند"};
                for (String suf : commonSuf) {
                    if (suf.startsWith(partial) && !suf.equals(partial)) {
                        out.add(norm.substring(0, zIdx) + ZWNJ + suf);
                        if (out.size() >= 3) return out;
                    }
                }
            }
            return out;
        }

        // Case B: User typed a valid word + "ها" without ZWNJ -> suggest plural inflections with ZWNJ
        if (norm.length() >= 4 && norm.endsWith("ها")) {
            String stem = norm.substring(0, norm.length() - 2);
            if (stem.length() >= 2 && vocabNoZwnj.contains(stem)) {
                out.add(stem + ZWNJ + "ها");
                out.add(stem + ZWNJ + "های");
                out.add(stem + ZWNJ + "هایی");
                return out;
            }
        }

        // Case C: User typed a valid word + "تر" -> suggest ZWNJ comparative & superlative
        if (norm.length() >= 4 && norm.endsWith("تر")) {
            String stem = norm.substring(0, norm.length() - 2);
            if (stem.length() >= 2 && vocabNoZwnj.contains(stem)) {
                out.add(stem + ZWNJ + "تر");
                out.add(stem + ZWNJ + "ترین");
                return out;
            }
        }

        return out;
    }
}
