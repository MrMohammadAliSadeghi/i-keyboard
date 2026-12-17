package com.ios27.liquidkeyboard;

import java.util.HashMap;
import java.util.Map;

public class KeyboardLayouts {

    public static final String[] NUMBER_ROW_EN = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
    public static final String[] NUMBER_ROW_FA = {"۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰"};
    public static final String[] NUMBER_ROW_AR = {"١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠"};

    public static final String[] QUICK_EMOJIS = {"🤩", "🥹", "🔥", "🙏", "🍿", "❤️", "✅", "😂"};

    public static boolean isRtlLanguage(String lang) {
        return "fa".equals(lang) || "ar".equals(lang) || "ku".equals(lang) || "ur".equals(lang) || "he".equals(lang);
    }

    public static String getLanguageFlag(String lang) {
        if (lang == null) return "🌐";
        switch (lang) {
            case "fa": return "🇮🇷";
            case "en": return "🇺🇸";
            case "ar": return "🇸🇦";
            case "tr": return "🇹🇷";
            case "ku": return "☀️";
            case "ur": return "🇵🇰";
            case "de": return "🇩🇪";
            case "fr": return "🇫🇷";
            case "es": return "🇪🇸";
            case "it": return "🇮🇹";
            case "pt": return "🇵🇹";
            case "ru": return "🇷🇺";
            case "uk": return "🇺🇦";
            case "nl": return "🇳🇱";
            case "pl": return "🇵🇱";
            case "sv": return "🇸🇪";
            case "no": return "🇳🇴";
            case "da": return "🇩🇰";
            case "fi": return "🇫🇮";
            case "cs": return "🇨🇿";
            case "ro": return "🇷🇴";
            case "hu": return "🇭🇺";
            case "el": return "🇬🇷";
            case "he": return "🇮🇱";
            case "hi": return "🇮🇳";
            case "ko": return "🇰🇷";
            case "id": return "🇮🇩";
            case "vi": return "🇻🇳";
            case "ka": return "🇬🇪";
            case "hy": return "🇦🇲";
            default: return "🌐";
        }
    }

    public static String getLanguageDisplayName(String lang, boolean enUi) {
        String flag = getLanguageFlag(lang) + " ";
        switch (lang) {
            case "fa": return flag + (enUi ? "Persian (فارسی)" : "فارسی");
            case "en": return flag + (enUi ? "English" : "انگلیسی (English)");
            case "ar": return flag + (enUi ? "Arabic (العربية)" : "عربی (العربية)");
            case "tr": return flag + (enUi ? "Turkish (Türkçe)" : "ترکی استانبولی (Türkçe)");
            case "ku": return flag + (enUi ? "Kurdish (کوردی)" : "کوردی (کوردی)");
            case "ur": return flag + (enUi ? "Urdu (اردو)" : "اردو (اردو)");
            case "de": return flag + (enUi ? "German (Deutsch)" : "آلمانی (Deutsch)");
            case "fr": return flag + (enUi ? "French (Français)" : "فرانسوی (Français)");
            case "es": return flag + (enUi ? "Spanish (Español)" : "اسپانیایی (Español)");
            case "it": return flag + (enUi ? "Italian (Italiano)" : "ایتالیایی (Italiano)");
            case "pt": return flag + (enUi ? "Portuguese (Português)" : "پرتغالی (Português)");
            case "ru": return flag + (enUi ? "Russian (Русский)" : "روسی (Русский)");
            case "uk": return flag + (enUi ? "Ukrainian (Українська)" : "اوکراینی (Українська)");
            case "nl": return flag + (enUi ? "Dutch (Nederlands)" : "هلندی (Nederlands)");
            case "pl": return flag + (enUi ? "Polish (Polski)" : "لهستانی (Polski)");
            case "sv": return flag + (enUi ? "Swedish (Svenska)" : "سوئدی (Svenska)");
            case "no": return flag + (enUi ? "Norwegian (Norsk)" : "نروژی (Norsk)");
            case "da": return flag + (enUi ? "Danish (Dansk)" : "دانمارکی (Dansk)");
            case "fi": return flag + (enUi ? "Finnish (Suomi)" : "فنلاندی (Suomi)");
            case "cs": return flag + (enUi ? "Czech (Čeština)" : "چکی (Čeština)");
            case "ro": return flag + (enUi ? "Romanian (Română)" : "رومانیایی (Română)");
            case "hu": return flag + (enUi ? "Hungarian (Magyar)" : "مجاری (Magyar)");
            case "el": return flag + (enUi ? "Greek (Ελληνικά)" : "یونانی (Ελληνικά)");
            case "he": return flag + (enUi ? "Hebrew (עברית)" : "عبری (עברית)");
            case "hi": return flag + (enUi ? "Hindi (हिन्दी)" : "هندی (हिन्दी)");
            case "ko": return flag + (enUi ? "Korean (한국어)" : "کره‌ای (한국어)");
            case "id": return flag + (enUi ? "Indonesian (Indonesia)" : "اندونزیایی (Indonesia)");
            case "vi": return flag + (enUi ? "Vietnamese (Tiếng Việt)" : "ویتنامی (Tiếng Việt)");
            case "ka": return flag + (enUi ? "Georgian (ქართული)" : "گرجی (ქართული)");
            case "hy": return flag + (enUi ? "Armenian (Հայերեն)" : "ارمنی (Հայերեն)");
            default: return flag + lang;
        }
    }

    public static String getVoiceLocale(String lang) {
        if (lang == null) return "en-US";
        switch (lang) {
            case "fa": return "fa-IR";
            case "ar": return "ar-SA";
            case "tr": return "tr-TR";
            case "ku": return "ckb-IQ";
            case "ur": return "ur-PK";
            case "de": return "de-DE";
            case "fr": return "fr-FR";
            case "es": return "es-ES";
            case "it": return "it-IT";
            case "pt": return "pt-BR";
            case "ru": return "ru-RU";
            case "uk": return "uk-UA";
            case "nl": return "nl-NL";
            case "pl": return "pl-PL";
            case "sv": return "sv-SE";
            case "no": return "nb-NO";
            case "da": return "da-DK";
            case "fi": return "fi-FI";
            case "cs": return "cs-CZ";
            case "ro": return "ro-RO";
            case "hu": return "hu-HU";
            case "el": return "el-GR";
            case "he": return "he-IL";
            case "hi": return "hi-IN";
            case "ko": return "ko-KR";
            case "id": return "id-ID";
            case "vi": return "vi-VN";
            case "ka": return "ka-GE";
            case "hy": return "hy-AM";
            default: return "en-US";
        }
    }

    public static String getSpaceLabel(String lang) {
        switch (lang) {
            case "fa": return "فاصله";
            case "ar": return "مسافة";
            case "ku": return "بۆشایی";
            case "ur": return "سپیس";
            case "tr": return "Boşluk";
            case "fr": return "espace";
            case "de": return "Leerzeichen";
            case "es": return "espacio";
            case "pt": return "espaço";
            case "ru": return "пробел";
            case "uk": return "пробіл";
            case "it": return "spazio";
            case "nl": return "spatie";
            case "pl": return "spacja";
            case "sv": return "mellanslag";
            case "no": return "mellomrom";
            case "da": return "mellemrum";
            case "fi": return "välilyönti";
            case "cs": return "mezerník";
            case "ro": return "spațiu";
            case "hu": return "szóköz";
            case "el": return "διάστημα";
            case "he": return "רווח";
            case "hi": return "स्पेस";
            case "ko": return "간격";
            case "id": return "spasi";
            case "vi": return "cách";
            case "ka": return "ჰარი";
            case "hy": return "բացատ";
            default: return "space";
        }
    }

    public static String getModeAlphaLabel(String lang) {
        switch (lang) {
            case "fa":
            case "ur": return "ابپ";
            case "ar": return "أبج";
            case "ku": return "ئەب";
            case "ru":
            case "uk": return "АБВ";
            case "el": return "ΑΒΓ";
            case "he": return "אבג";
            case "hi": return "कखग";
            case "ko": return "한글";
            case "ka": return "აბგ";
            case "hy": return "ԱԲԳ";
            default: return "ABC";
        }
    }

    public static String getModeNumLabel(String lang) {
        if ("fa".equals(lang) || "ku".equals(lang) || "ur".equals(lang)) return "۱۲۳";
        if ("ar".equals(lang)) return "١٢٣";
        return "123";
    }

    public static final String[][] FA_ALPHA = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ظ", "ط", "ز", "ر", "ذ", "د", "پ", "و", "چ", "BACKSPACE"}
    };

    public static final String[][] FA_ALPHA_GBOARD = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ظ", "ط", "ز", "ر", "ذ", "د", "پ", "و", "چ", "BACKSPACE"}
    };

    public static final String[][] FA_ALPHA_SAMSUNG = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "چ"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ظ", "ط", "ز", "ر", "ذ", "د", "پ", "و", "BACKSPACE"}
    };

    public static final String[][] FA_ALPHA_SONY = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ظ", "ط", "ز", "ر", "ذ", "د", "پ", "و", "چ", "ژ", "BACKSPACE"}
    };

    public static final String[][] FA_ALPHA_SHIFT = {
        {"ْ", "ٌ", "ٍ", "ً", "ُ", "ِ", "َ", "ّ", "ژ", "ة", "ؤ"},
        {"ئ", "إ", "أ", "آ", "ء", "«", "»", ":", "؛", "،", "ـ"},
        {"SHIFT", "ZWNJ", "؟", "!", ".", "«", "»", "(", ")", "﷼", "BACKSPACE"}
    };

    public static final String[][] FA_NUM = {
        {"۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰"},
        {"@", "#", "$", "_", "&", "-", "+", "(", ")", "/"},
        {"SYM", "*", "\"", "'", ":", "؛", "!", "؟", "BACKSPACE"}
    };

    public static final String[][] FA_SYM = {
        {"[", "]", "{", "}", "#", "%", "^", "*", "+", "="},
        {"_", "\\", "|", "~", "<", ">", "€", "£", "¥", "﷼"},
        {"NUM", "،", ".", "؟", "!", "ZWNJ", "«", "»", "BACKSPACE"}
    };

    public static final String[][] AR_ALPHA = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"},
        {"ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"},
        {"SHIFT", "ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ", "BACKSPACE"}
    };

    public static final String[][] AR_ALPHA_SHIFT = {
        {"َ", "ً", "ُ", "ٌ", "ِ", "ٍ", "ْ", "ّ", "ذ", "د", "أ"},
        {"إ", "آ", "لأ", "لإ", "لآ", "،", "؛", ":", "؟", "!", "ـ"},
        {"SHIFT", "«", "»", "(", ")", "-", "/", ".", ",", "BACKSPACE"}
    };

    public static final String[][] AR_NUM = {
        {"١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠"},
        {"@", "#", "$", "_", "&", "-", "+", "(", ")", "/"},
        {"SYM", "*", "\"", "'", ":", "؛", "!", "؟", "BACKSPACE"}
    };

    public static final String[][] KU_ALPHA = {
        {"چ", "پ", "ق", "ڤ", "ف", "غ", "ع", "ه", "خ", "ح", "ج"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ێ", "ۆ", "ز", "ر", "ڕ", "د", "ڵ", "و", "ژ", "BACKSPACE"}
    };

    public static final String[][] KU_ALPHA_SHIFT = {
        {"ض", "ص", "ث", "ط", "ظ", "ذ", "ة", "ؤ", "ئ", "أ", "إ"},
        {"آ", "ء", "ە", "ێ", "ۆ", "«", "»", ":", "؛", "،", "ـ"},
        {"SHIFT", "ZWNJ", "؟", "!", ".", "(", ")", "@", "#", "BACKSPACE"}
    };

    public static final String[][] EN_ALPHA = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l"},
        {"SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACKSPACE"}
    };

    public static final String[][] TR_ALPHA = {
        {"q", "w", "e", "r", "t", "y", "u", "ı", "o", "p", "ğ", "ü"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l", "ş", "i"},
        {"SHIFT", "z", "x", "c", "v", "b", "n", "m", "ö", "ç", "BACKSPACE"}
    };

    public static final String[][] FR_ALPHA = {
        {"a", "z", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"q", "s", "d", "f", "g", "h", "j", "k", "l", "m"},
        {"SHIFT", "w", "x", "c", "v", "b", "n", "é", "è", "ç", "BACKSPACE"}
    };

    public static final String[][] DE_ALPHA = {
        {"q", "w", "e", "r", "t", "z", "u", "i", "o", "p", "ü"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l", "ö", "ä"},
        {"SHIFT", "y", "x", "c", "v", "b", "n", "m", "ß", "BACKSPACE"}
    };

    public static final String[][] ES_ALPHA = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ"},
        {"SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACKSPACE"}
    };

    public static final String[][] RU_ALPHA = {
        {"й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х"},
        {"ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э"},
        {"SHIFT", "я", "ч", "с", "м", "и", "т", "ь", "б", "ю", "BACKSPACE"}
    };

    public static final String[][] IT_ALPHA = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l"},
        {"SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACKSPACE"}
    };

    public static final String[][] PT_ALPHA = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l", "ç"},
        {"SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACKSPACE"}
    };

    public static final String[][] UK_ALPHA = {
        {"й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х"},
        {"ф", "і", "в", "а", "п", "р", "о", "л", "д", "ж", "є"},
        {"SHIFT", "я", "ч", "с", "м", "и", "т", "ь", "б", "ю", "BACKSPACE"}
    };

    public static final String[][] SV_ALPHA = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p", "å"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l", "ö", "ä"},
        {"SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACKSPACE"}
    };

    public static final String[][] NO_ALPHA = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p", "å"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l", "ø", "æ"},
        {"SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACKSPACE"}
    };

    public static final String[][] EL_ALPHA = {
        {"ε", "ρ", "τ", "υ", "θ", "ι", "ο", "π"},
        {"α", "σ", "δ", "φ", "γ", "η", "ξ", "κ", "λ"},
        {"SHIFT", "ζ", "χ", "ψ", "ω", "β", "ν", "μ", "BACKSPACE"}
    };

    public static final String[][] HE_ALPHA = {
        {"ק", "ר", "א", "ט", "ו", "ן", "ם", "פ"},
        {"ש", "ד", "ג", "כ", "ע", "י", "ח", "ל", "ך", "ף"},
        {"SHIFT", "ז", "ס", "ב", "ה", "נ", "מ", "צ", "ת", "ץ", "BACKSPACE"}
    };

    public static final String[][] UR_ALPHA = {
        {"ق", "و", "ع", "ر", "ت", "ے", "ء", "ی", "ہ", "پ"},
        {"ا", "س", "د", "ف", "گ", "ح", "ج", "ک", "ل"},
        {"SHIFT", "ز", "ش", "چ", "ط", "ب", "ن", "م", "BACKSPACE"}
    };

    public static final String[][] UR_ALPHA_SHIFT = {
        {"ض", "ص", "ث", "ڑ", "ٹ", "ئ", "آ", "ژ", "ھ", "خ"},
        {"ذ", "ڈ", "غ", "ظ", "ذ", "خ", "ض", "ڑ", "ں"},
        {"SHIFT", "؟", "۔", "،", "!", "؛", ":", "(", ")", "BACKSPACE"}
    };

    public static final String[][] HI_ALPHA = {
        {"क", "ख", "ग", "घ", "च", "ज", "ट", "ड", "त", "द"},
        {"न", "प", "ब", "भ", "म", "य", "र", "ल", "व", "स"},
        {"SHIFT", "ह", "अ", "आ", "इ", "उ", "ए", "ओ", "ा", "ि", "BACKSPACE"}
    };

    public static final String[][] KO_ALPHA = {
        {"ㅂ", "ㅈ", "ㄷ", "ㄱ", "ㅅ", "ㅛ", "ㅕ", "ㅑ", "ㅐ", "ㅔ"},
        {"ㅁ", "ㄴ", "ㅇ", "ㄹ", "ㅎ", "ㅗ", "ㅓ", "ㅏ", "ㅣ"},
        {"SHIFT", "ㅋ", "ㅌ", "ㅊ", "ㅍ", "ㅠ", "ㅜ", "ㅡ", "BACKSPACE"}
    };

    public static final String[][] KA_ALPHA = {
        {"ქ", "წ", "ე", "რ", "ტ", "ყ", "უ", "ი", "ო", "პ"},
        {"ა", "ს", "დ", "ფ", "გ", "ჰ", "ჯ", "კ", "ლ"},
        {"SHIFT", "ზ", "ხ", "ც", "ვ", "ბ", "ნ", "მ", "BACKSPACE"}
    };

    public static final String[][] HY_ALPHA = {
        {"է", "թ", "փ", "ձ", "ջ", "ր", "չ", "ճ", "ժ", "ծ"},
        {"ք", "ո", "ե", "ռ", "տ", "ը", "ւ", "ի", "օ", "պ"},
        {"SHIFT", "ա", "ս", "դ", "ֆ", "գ", "հ", "կ", "լ", "մ", "ն", "BACKSPACE"}
    };

    public static String[][] getAlphaRowsForLanguage(String lang, String layoutStyle, boolean isShift) {
        if ("fa".equals(lang)) {
            if (isShift) return FA_ALPHA_SHIFT;
            if ("gboard".equals(layoutStyle)) return FA_ALPHA_GBOARD;
            if ("samsung".equals(layoutStyle)) return FA_ALPHA_SAMSUNG;
            if ("sony".equals(layoutStyle)) return FA_ALPHA_SONY;
            return FA_ALPHA;
        }
        if ("ar".equals(lang)) return isShift ? AR_ALPHA_SHIFT : AR_ALPHA;
        if ("ku".equals(lang)) return isShift ? KU_ALPHA_SHIFT : KU_ALPHA;
        if ("ur".equals(lang)) return isShift ? UR_ALPHA_SHIFT : UR_ALPHA;
        switch (lang) {
            case "tr": return TR_ALPHA;
            case "fr": return FR_ALPHA;
            case "de": return DE_ALPHA;
            case "es": return ES_ALPHA;
            case "ru": return RU_ALPHA;
            case "uk": return UK_ALPHA;
            case "it": return IT_ALPHA;
            case "pt": return PT_ALPHA;
            case "sv":
            case "fi": return SV_ALPHA;
            case "no":
            case "da": return NO_ALPHA;
            case "el": return EL_ALPHA;
            case "he": return HE_ALPHA;
            case "hi": return HI_ALPHA;
            case "ko": return KO_ALPHA;
            case "ka": return KA_ALPHA;
            case "hy": return HY_ALPHA;
            default:   return EN_ALPHA; // en, nl, pl, cs, ro, hu, id, vi (with full diacritics on long-press!)
        }
    }

    public static final String[][] EN_NUM = {
        {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
        {"@", "#", "$", "_", "&", "-", "+", "(", ")", "/"},
        {"SYM", "*", "\"", "'", ":", ";", "!", "?", "BACKSPACE"}
    };

    public static final String[][] EN_SYM = {
        {"[", "]", "{", "}", "#", "%", "^", "*", "+", "="},
        {"_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•"},
        {"NUM", ".", ",", "?", "!", "'", "BACKSPACE"}
    };

    public static final String[][] NUMPAD_LATIN = {
        {"1", "2", "3", "-"},
        {"4", "5", "6", "+"},
        {"7", "8", "9", "BACKSPACE"},
        {"DIGIT_LANG", "0", ".", "RETURN"}
    };

    public static final String[][] NUMPAD_PERSIAN = {
        {"۱", "۲", "۳", "-"},
        {"۴", "۵", "۶", "+"},
        {"۷", "۸", "۹", "BACKSPACE"},
        {"DIGIT_LANG", "۰", ".", "RETURN"}
    };

    public static final Map<String, String[]> ALTERNATES = new HashMap<>();
    static {
        ALTERNATES.put("ا", new String[]{"آ", "أ", "إ", "ٱ"});
        ALTERNATES.put("ه", new String[]{"ة", "هٔ", "ۀ", "ە"});
        ALTERNATES.put("ی", new String[]{"ئ", "ي", "ى", "ێ"});
        ALTERNATES.put("ي", new String[]{"ى", "ئ", "ی"});
        ALTERNATES.put("و", new String[]{"ؤ", "ۆ"});
        ALTERNATES.put("ک", new String[]{"ك"});
        ALTERNATES.put("ك", new String[]{"ک"});
        ALTERNATES.put("ز", new String[]{"ژ"});
        ALTERNATES.put("د", new String[]{"ذ"});
        ALTERNATES.put("ر", new String[]{"ڕ"});
        ALTERNATES.put("ل", new String[]{"ڵ"});
        ALTERNATES.put("a", new String[]{"à", "á", "â", "ä", "ã", "å", "æ"});
        ALTERNATES.put("e", new String[]{"è", "é", "ê", "ë", "€"});
        ALTERNATES.put("i", new String[]{"ì", "í", "î", "ï", "ı"});
        ALTERNATES.put("o", new String[]{"ò", "ó", "ô", "ö", "õ", "ø", "œ"});
        ALTERNATES.put("u", new String[]{"ù", "ú", "û", "ü"});
        ALTERNATES.put("c", new String[]{"ç", "ć", "č"});
        ALTERNATES.put("s", new String[]{"ş", "ß", "ś", "š"});
        ALTERNATES.put("n", new String[]{"ñ", "ń"});
        ALTERNATES.put("g", new String[]{"ğ"});
        ALTERNATES.put("y", new String[]{"ÿ", "ý"});
        ALTERNATES.put("е", new String[]{"ё"});
        ALTERNATES.put("ь", new String[]{"ъ"});
        ALTERNATES.put("?", new String[]{"¿"});
        ALTERNATES.put("!", new String[]{"¡"});
    }

    public static final String[] FA_SUGGESTIONS = {
        "سلام", "ممنون", "چطوری؟", "عالیه", "خوبی", "مرسی", "باشه", "حتماً",
        "لطفاً", "ببخشید", "می‌خوام", "می‌شه", "امروز", "فردا", "دوست", "خیلی"
    };

    public static final String[] EN_SUGGESTIONS = {
        "The", "To", "the", "Hello", "Thanks", "Awesome", "Good", "Morning",
        "Great", "Sure", "Please", "Today", "Tomorrow", "Love"
    };

    public static final String[] EMOJI_TAB_ICONS = {"🕒", "😀", "👋", "🐶", "🍕", "✈️", "⚽", "💡", "❤️‍🔥", "🏳️"};
    public static final String[] EMOJI_TITLES_EN = {
        "Recents", "Smileys & Emotion", "People & Gestures", "Animals & Nature",
        "Food & Drink", "Travel & Places", "Activities & Sports", "Objects", "Symbols", "Flags"
    };
    public static final String[] EMOJI_TITLES_FA = {
        "اخیر", "چهره و احساس", "افراد و دست‌ها", "حیوانات و طبیعت",
        "خوراکی و نوشیدنی", "سفر و مکان‌ها", "ورزش و سرگرمی", "اشیا", "نمادها", "پرچم کشورها"
    };

    public static final String[][] EMOJI_CATS = {
        {"🤩", "🥹", "🔥", "🙏", "🍿", "❤️", "✅", "😂", "😍", "✨", "👍", "😭", "😎", "🥰", "🎉", "💯", "🤝", "🫶", "🤍", "🌹", "☕", "📱", "🚀", "🥳"},
        {
            "😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","🫠","😉","😊","😇","🥰","😍","🤩","😘","😗","☺️","😚","😙","🥲","😋",
            "😛","😜","🤪","😝","🤑","🤗","🤭","🫢","🫣","🤫","🤔","🫡","🤐","🤨","😐","😑","😶","🫥","😶‍🌫️","😏","😒","🙄","😬","😮‍💨","🤥",
            "🫨","🙂‍↔️","🙂‍↕️","😌","😔","😪","🤤","😴","🫩","😷","🤒","🤕","🤢","🤮","🤧","🥵","🥶","🥴","😵","😵‍💫","🤯","🤠","🥳","🥸","😎",
            "🤓","🧐","😕","🫤","😟","🙁","☹️","😮","😯","😲","😳","🥺","🥹","😦","😧","😨","😰","😥","😢","😭","😱","😖","😣","😞","😓",
            "😩","😫","🥱","😤","😡","😠","🤬","😈","👿","💀","☠️","💩","🤡","👹","👺","👻","👽","👾","🤖","😺","😸","😹","😻","😼","😽",
            "🙀","😿","😾","🙈","🙉","🙊","💋","💌","💘","💝","💖","💗","💓","💞","💕","💟","❣️","💔","❤️‍🔥","❤️‍🩹","❤️","🩷","🧡","💛","💚",
            "💙","🩵","💜","🤎","🖤","🩶","🤍","💯","💢","💥","💫","💦","💨","🕳️","💬","👁️‍🗨️","🗨️","🗯️","💭","💤"
        },
        {
            "👋","🤚","🖐️","✋","🖖","🫱","🫲","🫳","🫴","🫷","🫸","👌","🤌","🤏","✌️","🤞","🫰","🤟","🤘","🤙","👈","👉","👆","🖕","👇",
            "☝️","🫵","👍","👎","✊","👊","🤛","🤜","👏","🙌","🫶","👐","🤲","🤝","🙏","✍️","💅","🤳","💪","🦾","🦿","🦵","🦶","👂","🦻",
            "👃","🧠","🫀","🫁","🦷","🦴","👀","👁️","👅","👄","🫦","👶","🧒","👦","👧","🧑","👱","👨","🧔","👩","🧓","👴","👵","🙍","🙎",
            "🙅","🙆","💁","🙋","🧏","🙇","🤦","🤷","👮","🕵️","💂","🥷","👷","🫅","🤴","👸","👳","👲","🧕","🤵","👰","🤰","🫃","🫄","🤱",
            "👼","🎅","🤶","🧑‍🎄","🦸","🦹","🧙","🧚","🧛","🧜","🧝","🧞","🧟","🧌","💆","💇","🚶","🧍","🧎","🏃","💃","🕺","👯","🧖","🧗",
            "🤺","🏇","⛷️","🏂","🏌️","🏄","🚣","🏊","⛹️","🏋️","🚴","🚵","🤸","🤼","🤽","🤾","🤹","🧘","🛀","🛌","👫","👬","👭","💏","💑",
            "🫂","👪","🗣️","👤","👥","👣","🫆"
        },
        {
            "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐻‍❄️","🐨","🐯","🦁","🐮","🐷","🐽","🐸","🐵","🐔","🐧","🐦","🐦‍⬛","🐤","🐣","🐥","🦆",
            "🦅","🦉","🦇","🐺","🐗","🐴","🦄","🐝","🪱","🐛","🦋","🐌","🐞","🐜","🪰","🪲","🪳","🦟","🦗","🕷️","🕸️","🦂","🐢","🐍","🦎",
            "🦖","🦕","🐙","🦑","🦐","🦞","🦀","🪸","🪼","🐡","🐠","🐟","🐬","🐳","🐋","🦈","🐊","🐅","🐆","🦓","🦍","🦧","🦣","🐘","🦛",
            "🦏","🐪","🐫","🦒","🦘","🦬","🐃","🐂","🐄","🫎","🫏","🐎","🐖","🐏","🐑","🦙","🐐","🦌","🐕","🐩","🦮","🐕‍🦺","🐈","🐈‍⬛","🪽",
            "🪶","🐓","🦃","🦤","🦚","🦜","🦢","🦩","🕊️","🪿","🐦‍🔥","🐇","🦝","🦨","🦡","🦫","🦦","🦥","🐁","🐀","🐿️","🦔","🐾","🐉","🐲",
            "🌵","🎄","🌲","🌳","🌴","🪵","🌱","🌿","☘️","🍀","🎍","🪴","🎋","🍃","🍂","🍁","🪹","🪺","🍄","🍄‍🟫","🐚","🪨","🌾","💐","🌷",
            "🌹","🥀","🪷","🌺","🌸","🌼","🌻","🪻","🪾","🌞","🌝","🌛","🌜","🌚","🌕","🌖","🌗","🌘","🌑","🌒","🌓","🌔","🌙","🌎","🌍",
            "🌏","🪐","💫","⭐","🌟","✨","⚡","☄️","💥","🔥","🌪️","🌈","☀️","🌤️","⛅","🌥️","☁️","🌦️","🌧️","⛈️","🌩️","🌨️","❄️","☃️","⛄",
            "🌬️","💨","💧","💦","🫧","☔","☂️","🌊","🌫️"
        },
        {
            "🍏","🍎","🍐","🍊","🍋","🍋‍🟩","🍌","🍉","🍇","🍓","🫐","🍈","🍒","🍑","🥭","🍍","🥥","🥝","🍅","🍆","🥑","🥦","🥬","🥒","🌶️",
            "🫑","🌽","🥕","🫒","🧄","🧅","🫚","🫛","🫜","🥔","🍠","🥐","🥯","🍞","🥖","🥨","🧀","🥚","🍳","🧈","🥞","🧇","🥓","🥩","🍗",
            "🍖","🦴","🌭","🍔","🍟","🍕","🫓","🥪","🥙","🧆","🌮","🌯","🫔","🥗","🥘","🫕","🥫","🍝","🍜","🍲","🍛","🍣","🍱","🥟","🦪",
            "🍤","🍙","🍚","🍘","🍥","🥠","🥮","🍢","🍡","🍧","🍨","🍦","🥧","🧁","🍰","🎂","🍮","🍭","🍬","🍫","🍿","🍩","🍪","🌰","🥜",
            "🫘","🍯","🥛","🍼","🫖","☕","🍵","🧃","🥤","🧋","🫙","🍶","🍺","🍻","🥂","🍷","🫗","🥃","🍸","🍹","🧉","🍾","🧊","🥄","🍴",
            "🍽️","🥣","🥡","🥢","🧂"
        },
        {
            "🚗","🚕","🚙","🚌","🚎","🏎️","🚓","🚑","🚒","🚐","🛻","🚚","🚛","🚜","🦯","🦽","🦼","🛴","🚲","🛵","🏍️","🛺","🚨","🚔","🚍",
            "🚘","🚖","🚡","🚠","🚟","🚃","🚋","🚞","🚝","🚄","🚅","🚈","🚂","🚆","🚇","🚊","🚉","✈️","🛫","🛬","🛩️","💺","🛰️","🚀","🛸",
            "🚁","🛶","⛵","🚤","🛥️","🛳️","⛴️","🚢","⚓","🪝","⛽","🚧","🚦","🚥","🚏","🗺️","🗿","🗽","🗼","🏰","🏯","🏟️","🎡","🎢","🎠",
            "⛲","⛱️","🏖️","🏝️","🏜️","🌋","⛰️","🏔️","🗻","🏕️","⛺","🛖","🏠","🏡","🏘️","🏚️","🏗️","🏭","🏢","🏬","🏣","🏤","🏥","🏦","🏨",
            "🏪","🏫","🏩","💒","🏛️","⛪","🕌","🕍","🛕","🕋","⛩️","🛤️","🛣️","🗾","🎑","🏞️","🌅","🌄","🌠","🎇","🎆","🌇","🌆","🏙️","🌃",
            "🌌","🌉","🌁","⌚","🧭","⏰","⏱️","⏲️","🕰️","🕛","🕧","🕐","🕜","🕑","🕝","🕒","🕞","🕓","🕟","🕔","🕠","🕕","🕡","🕖","🕢"
        },
        {
            "⚽","🏀","🏈","⚾","🥎","🎾","🏐","🏉","🥏","🎱","🪀","🏓","🏸","🏒","🏑","🥍","🏏","🪃","🥅","⛳","🪁","🏹","🎣","🤿","🥊",
            "🥋","🎽","🛹","🛼","🛷","⛸️","🥌","🎿","⛷️","🏂","🪂","🏋️","🤼","🤸","⛹️","🤺","🤾","🏌️","🏇","🧘","🏄","🏊","🤽","🚣","🧗",
            "🚵","🚴","🏆","🥇","🥈","🥉","🏅","🎖️","🏵️","🎗️","🎫","🎟️","🎪","🤹","🎭","🩰","🎨","🎬","🎤","🎧","🎼","🎹","🥁","🪘","🎷",
            "🎺","🪗","🎸","🪕","🎻","🪈","🪇","🪉","🎲","♟️","🎯","🎳","🎮","🎰","🧩","🎉","🎊","🎈","🎁","🎀","🪅","🪩","🎇","🎆","🧨",
            "✨","🎋","🎍","🎎","🎏","🎐","🎑","🧧","🎃","🎄","🏅"
        },
        {
            "📱","📲","💻","⌨️","🖥️","🖨️","🖱️","🖲️","🕹️","🗜️","💽","💾","💿","📀","📼","📷","📸","📹","🎥","📽️","🎞️","📞","☎️","📟","📠",
            "📺","📻","🎙️","🎚️","🎛️","🧭","⏱️","⏲️","⏰","🕰️","⌛","⏳","📡","🔋","🪫","🔌","💡","🔦","🕯️","🪔","🧯","🛢️","💸","💵","💴",
            "💶","💷","🪙","💰","💳","💎","⚖️","🪜","🧰","🪛","🔧","🔨","⚒️","🛠️","⛏️","🪚","🔩","⚙️","🪤","🧱","⛓️","⛓️‍💥","🧲","🪏","🔫",
            "💣","🧨","🪓","🔪","🗡️","⚔️","🛡️","🚬","⚰️","🪦","⚱️","🏺","🔮","📿","🧿","🪬","💈","⚗️","🔭","🔬","🕳️","🩹","🩺","🩻","🩼",
            "💊","💉","🩸","🧬","🦠","🧫","🧪","🌡️","🧹","🪠","🧺","🧻","🚽","🚰","🚿","🛁","🧼","🪥","🪒","🧽","🪣","🧴","🛎️","🔑","🗝️",
            "🚪","🪑","🛋️","🛏️","🛌","🧸","🪆","🖼️","🪞","🪟","🛍️","🛒","🎁","🎈","🎏","🎀","🪄","🪅","🎊","🎉","✉️","📩","📨","📧","💌",
            "📥","📤","📦","🏷️","🪧","📪","📫","📬","📭","📮","📯","📜","📃","📄","📑","🧾","📊","📈","📉","🗒️","🗓️","📆","📅","🗑️","📇",
            "🗃️","🗳️","🗄️","📋","📁","📂","🗂️","🗞️","📰","📓","📔","📒","📕","📗","📘","📙","📚","📖","🔖","🧷","🔗","📎","🖇️","📐","📏",
            "🧮","📌","📍","✂️","🖊️","🖋️","✒️","🖌️","🖍️","📝","✏️","🔍","🔎","🔏","🔐","🔒","🔓","🪭","🪮","🫟","👑","👒","🎩","🎓","🧢",
            "⛑️","🪖","💄","💍","💼","🎒","🧳","👓","🕶️","🥽","👔","👕","👖","🧣","🧤","🧥","🧦","👗","👘","🥻","🩱","🩲","🩳","👙","👚",
            "👛","👜","👝","👟","👞","🥾","🥿","👠","👡","🩰","👢"
        },
        {
            "❤️","🩷","🧡","💛","💚","💙","🩵","💜","🤎","🖤","🩶","🤍","💔","❤️‍🔥","❤️‍🩹","❣️","💕","💞","💓","💗","💖","💘","💝","💟","☮️",
            "✝️","☪️","🕉️","☸️","🪯","✡️","🔯","🕎","☯️","☦️","🛐","⛎","♈","♉","♊","♋","♌","♍","♎","♏","♐","♑","♒","♓","🆔",
            "⚛️","🉑","☢️","☣️","📴","📳","🈶","🈚","🈸","🈺","🈷️","✴️","🆚","💮","🉐","㊙️","㊗️","🈴","🈵","🈹","🈲","🅰️","🅱️","🆎","🆑",
            "🅾️","🆘","❌","⭕","🛑","⛔","📛","🚫","💯","💢","♨️","🚷","🚯","🚳","🚱","🔞","📵","🚭","❗","❕","❓","❔","‼️","⁉️","🔅",
            "🔆","〽️","⚠️","🚸","🔱","⚜️","🔰","♻️","✅","🈯","💹","❇️","✳️","❎","🌐","💠","Ⓜ️","🌀","💤","🏧","🚾","♿","🅿️","🛗","🈳",
            "🈂️","🛂","🛃","🛄","🛅","🚹","🚺","🚼","⚧️","🚻","🚮","🎦","📶","🛜","🎦","🔣","ℹ️","🔤","🔡","🔠","🆖","🆗","🆙","🆒","🆕",
            "🆓","0️⃣","1️⃣","2️⃣","3️⃣","4️⃣","5️⃣","6️⃣","7️⃣","8️⃣","9️⃣","🔟","🔢","#️⃣","*️⃣","⏏️","▶️","⏸️","⏯️","⏹️","⏺️","⏭️","⏮️","⏩","⏪",
            "⏫","⏬","◀️","🔼","🔽","➡️","⬅️","⬆️","⬇️","↗️","↘️","↙️","↖️","↕️","↔️","↪️","↩️","⤴️","⤵️","🔀","🔁","🔂","🔄","🔃","🎵",
            "🎶","➕","➖","➗","✖️","🟰","♾️","💲","💱","™️","©️","®️","〰️","➰","➿","🔚","🔙","🔛","🔝","🔜","✔️","☑️","🔘","🔴","🟠",
            "🟡","🟢","🔵","🟣","⚫","⚪","🟤","🔺","🔻","🔸","🔹","🔶","🔷","🔳","🔲","▪️","▫️","◾","◽","◼️","◻️","🟥","🟧","🟨","🟩",
            "🟦","🟪","⬛","⬜","🟫","🔈","🔇","🔉","🔊","🔔","🔕","📣","📢","♠️","♣️","♥️","♦️","🃏","🎴","🀄"
        },
        {
            "🇮🇷","🇺🇸","🇬🇧","🇨🇦","🇩🇪","🇫🇷","🇮🇹","🇪🇸","🇹🇷","🇦🇪","🇸🇦","🇶🇦","🇰🇼","🇴🇲","🇧🇭","🇮🇶","🇦🇫","🇵🇰","🇦🇿","🇦🇲",
            "🇬🇪","🇹🇯","🇺🇿","🇹🇲","🇰🇿","🇰🇬","🇸🇾","🇱🇧","🇯🇴","🇵🇸","🇾🇪","🇪🇬","🇲🇦","🇩🇿","🇹🇳","🇱🇾","🇸🇩","🇯🇵","🇰🇷","🇨🇳",
            "🇹🇼","🇭🇰","🇲🇴","🇮🇳","🇧🇩","🇱🇰","🇳🇵","🇹🇭","🇻🇳","🇲🇾","🇮🇩","🇸🇬","🇵🇭","🇦🇺","🇳🇿","🇷🇺","🇺🇦","🇧🇾","🇵🇱","🇨🇿",
            "🇸🇰","🇭🇺","🇷🇴","🇧🇬","🇬🇷","🇵🇹","🇳🇱","🇧🇪","🇱🇺","🇨🇭","🇦🇹","🇸🇪","🇳🇴","🇩🇰","🇫🇮","🇮🇸","🇮🇪","🇭🇷","🇷🇸","🇸🇮",
            "🇧🇦","🇦🇱","🇲🇰","🇲🇪","🇽🇰","🇱🇹","🇱🇻","🇪🇪","🇲🇹","🇨🇾","🇲🇽","🇧🇷","🇦🇷","🇨🇴","🇨🇱","🇵🇪","🇻🇪","🇪🇨","🇺🇾","🇵🇾",
            "🇧🇴","🇨🇷","🇵🇦","🇨🇺","🇩🇴","🇯🇲","🇿🇦","🇳🇬","🇰🇪","🇪🇹","🇬🇭","🇸🇳","🇹🇿","🇺🇬","🇨🇲","🇿🇼","🇿🇲","🇲🇬","🇪🇺","🇺🇳",
            "🇦🇩","🇦🇬","🇦🇮","🇦🇴","🇦🇶","🇦🇸","🇦🇼","🇦🇽","🇧🇧","🇧🇫","🇧🇮","🇧🇯","🇧🇱","🇧🇲","🇧🇳","🇧🇶","🇧🇸","🇧🇹","🇧🇻","🇧🇼",
            "🇧🇿","🇨🇨","🇨🇩","🇨🇫","🇨🇬","🇨🇮","🇨🇰","🇨🇵","🇨🇻","🇨🇼","🇨🇽","🇩🇬","🇩🇯","🇩🇲","🇪🇦","🇪🇭","🇪🇷","🇫🇯","🇫🇰","🇫🇲",
            "🇫🇴","🇬🇦","🇬🇩","🇬🇫","🇬🇬","🇬🇮","🇬🇱","🇬🇲","🇬🇳","🇬🇵","🇬🇶","🇬🇸","🇬🇹","🇬🇺","🇬🇼","🇬🇾","🇭🇲","🇭🇳","🇭🇹","🇮🇨",
            "🇮🇱","🇮🇲","🇮🇴","🇯🇪","🇰🇭","🇰🇮","🇰🇲","🇰🇳","🇰🇵","🇰🇾","🇱🇦","🇱🇨","🇱🇮","🇱🇷","🇱🇸","🇲🇨","🇲🇩","🇲🇫","🇲🇭","🇲🇱",
            "🇲🇲","🇲🇳","🇲🇵","🇲🇶","🇲🇷","🇲🇸","🇲🇺","🇲🇻","🇲🇼","🇲🇿","🇳🇦","🇳🇨","🇳🇪","🇳🇫","🇳🇮","🇳🇷","🇳🇺","🇵🇫","🇵🇬","🇵🇲",
            "🇵🇳","🇵🇷","🇵🇼","🇷🇪","🇷🇼","🇸🇧","🇸🇨","🇸🇭","🇸🇯","🇸🇱","🇸🇲","🇸🇴","🇸🇷","🇸🇸","🇸🇹","🇸🇻","🇸🇽","🇸🇿","🇹🇦","🇹🇨",
            "🇹🇩","🇹🇫","🇹🇬","🇹🇰","🇹🇱","🇹🇴","🇹🇹","🇹🇻","🇺🇲","🇻🇦","🇻🇨","🇻🇬","🇻🇮","🇻🇺","🇼🇫","🇼🇸","🇾🇹","🏴󠁧󠁢󠁥󠁮󠁧󠁿","🏴󠁧󠁢󠁳󠁣󠁴󠁿","🏴󠁧󠁢󠁷󠁬󠁳󠁿",
            "🏳️","🏴","🏁","🚩","🏳️‍🌈","🏳️‍⚧️","🏴‍☠️","🎌"
        }
    };

    public static final String[] EMOJI_FILTER_EN = {"All", "Laugh", "Love", "Fire", "Hands", "Party"};
    public static final String[] EMOJI_FILTER_FA = {"همه", "خنده", "عشق", "داغ", "دست", "جشن"};
    public static final String[][] EMOJI_FILTER_SETS = {
        null,
        {"😂", "🤣", "😄", "😁", "😆", "😅", "😜", "🤪", "😋", "😊", "😉", "🥹"},
        {"❤️", "🥰", "😍", "😘", "🩷", "💖", "💘", "🫶", "🤍", "💕", "🌹", "🥹"},
        {"🔥", "✨", "💯", "⚡", "🌟", "🤩", "😎", "🚀", "💥", "👑", "🏆", "💫"},
        {"👋", "👍", "👏", "🙌", "🙏", "🤝", "✌️", "👌", "🤌", "🫶", "💪", "🤙"},
        {"🥳", "🎉", "🎈", "🎁", "🍿", "🎂", "🍰", "🥂", "🎶", "✨", "🏆", "🎊"}
    };
}
