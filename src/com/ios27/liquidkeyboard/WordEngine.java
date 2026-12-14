package com.ios27.liquidkeyboard;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Fast offline Persian & English spell-checker, autocorrect, word-suggestion,
 * bigram next-word prediction, and on-device personal learning engine.
 */
public class WordEngine {

    public static final String[] FA_WORDS = {
        "سلام","درود","خوبی","خوبید","چطوری","چطورید","ممنون","ممنونم","مرسی","متشکرم","سپاس","سپاسگزارم",
        "ببخشید","لطفاً","حتماً","واقعاً","تقریباً","اصلاً","کاملاً","مخصوصاً","معمولاً","احتمالاً","ظاهراً","نهایتاً",
        "باشه","چشم","عالی","عالیه","خیلی","خوب","خوبم","خوشحالم","قربانت","قربونت","فدات","عزیزم","عشقم","جانم",
        "دوست","دوستت","دوستم","دوستان","رفیق","همکار","مشتری","مدیر","آقا","خانم","استاد","معلم","دکتر","مهندس",
        "دارم","داری","داره","داریم","دارید","دارن","ندارم","نداری","نداره","نداریم","ندارن",
        "می‌خوام","می‌خواهم","می‌خوای","می‌خواد","می‌خوایم","می‌خواستم","نمی‌خوام","می‌شه","می‌شود","نمی‌شه","نمی‌شود",
        "می‌دونم","می‌دانم","نمی‌دونم","نمی‌دانم","می‌تونم","می‌توانم","نمی‌تونم","نمی‌توانم","می‌کنم","می‌کنی","می‌کنه",
        "می‌کنیم","می‌کنید","می‌کنند","نمی‌کنم","می‌رم","می‌ری","می‌ره","می‌ریم","می‌آم","می‌آی","می‌آد","می‌آیم",
        "می‌بینم","می‌بینمت","می‌گم","می‌گی","می‌گه","می‌گیم","می‌دم","می‌دی","می‌ده","می‌دیم","می‌زنم","می‌فرستم",
        "گفتم","گفتی","گفت","گفتیم","رفتم","رفتی","رفت","رفتیم","اومدم","اومدی","اومد","اومدیم","رسیدم","رسیدی","رسید",
        "کردم","کردی","کرد","کردیم","دادم","دادی","داد","شدم","شدی","شد","شده","بود","بودم","بودی","بودیم","هستم",
        "هستی","هست","هستیم","هستید","هستند","نیست","نیستم","نیستی","نیستیم",
        "امروز","فردا","پس‌فردا","دیروز","پریروز","الان","حالا","فعلاً","بعداً","زود","زودی","دیر","همیشه","هیچوقت","گاهی",
        "صبح","ظهر","عصر","شب","نصف‌شب","ساعت","دقیقه","ثانیه","روز","هفته","ماه","سال","امسال","پارسال",
        "بخیر","خسته","نباشید","نباشی","موفق","باشید","باشی","سلامت","زنده","پاینده","برقرار",
        "تولدت","عیدت","مبارک","انشالله","ماشالله","خدا","خدایا","حافظ","خداحافظ","شکر","قوت","خواهش","قابلی",
        "مراقب","خودت","خودتون","باش","بیا","بیایید","بریم","برم","برسم","ببین","ببینم","بگو","بگم","بده","بدید",
        "بگیر","بگیرم","بزن","بزنم","بفرست","بفرستم","بفرستید","ارسال","پیام","پیغام","تماس","زنگ","شماره","تلفن",
        "آدرس","لوکیشن","موقعیت","عکس","تصویر","فیلم","ویدیو","ویس","صدا","آهنگ","موزیک","گوشی","موبایل","کیبورد",
        "اینترنت","وای‌فای","شارژ","شارژر","باتری","صفحه","اسکرین‌شات",
        "کارت","بانک","بانکی","حساب","رمز","کد","تایید","پرداخت","واریز","انتقال","مبلغ","تومان","ریال","قیمت","تخفیف",
        "خرید","فروش","سفارش","فاکتور","رسید","ارسالی","پیک","پست",
        "کار","کارها","شرکت","دفتر","جلسه","پروژه","گزارش","ایمیل","فایل","لینک","سایت","برنامه","اپلیکیشن","آپدیت",
        "نسخه","تست","بررسی","توضیح","پاسخ","جواب","سوال","مشکل","مشکلی","راهکار","پیشنهاد","هماهنگ","هماهنگی","اطلاع",
        "خانه","خونه","خونه‌ام","اتاق","آشپزخانه","ماشین","تاکسی","اسنپ","مترو","اتوبوس","خیابان","کوچه","میدان",
        "تهران","ایران","مشهد","اصفهان","شیراز","تبریز","کرج","رشت","کیش","شمال",
        "دانشگاه","مدرسه","کلاس","امتحان","نمره","درس","کتاب","جزوه","تکلیف","دانشجو","پزشک","دارو","داروخانه","بیمارستان",
        "غذا","ناهار","شام","صبحانه","چای","قهوه","آب","میوه","شیرینی","کیک","پیتزا","کباب","رستوران","کافه",
        "سفر","مسافرت","هتل","پرواز","بلیط","قطار","هواپیما","چمدان",
        "پدر","مادر","مامان","بابا","برادر","خواهر","همسر","فرزند","بچه","خانواده","فامیل","مهمان","مهمانی",
        "بله","آره","نه","خیر","شاید","البته","فقط","همه","هیچ","چرا","کجا","کجایی","کی","چطور","چقدر","چند","کدوم",
        "چه","چی","چیکار","خبر","تازه","این","اون","اینجا","اونجا","اینطوری","اونطوری","همین","همان","همینطور",
        "من","منم","تو","توام","او","ما","شما","آنها","ایشون","خودم","خودش","خودمون",
        "برای","درباره","مورد","بدون","همراه","کنار","قبل","بعد","روی","زیر","داخل","بیرون","بین","تا","از","به","در","با","ولی","اما","چون","اگر","اگه","وقتی","هر","هم",
        "شروع","پایان","تموم","تمام","ادامه","تغییر","تنظیمات","انتخاب","حذف","اضافه","جدید","قدیمی","بزرگ","کوچک",
        "زیاد","کم","بهتر","بهترین","سریع","ساده","راحت","سخت","مهم","لازم","آماده","منتظر","منتظرم","نگران","خوشحال","ناراحت",
        "انجام","قرار","بذاریم","بذار","وقت","دستت","درد","نکنه","طلا","دمت","گرم","ایول","باریکلا","آفرین","مخلصم","ارادت",
        "حالت","حالتون","چطوره","خوبه","زحمت","لطف","خدمتم","درخدمتم","امید","امیدوارم","به‌زودی","نظرم","بنظرم","والا","راستی","حیف","کاش"
    };

    public static final String[] EN_WORDS = {
        "the","be","to","of","and","a","in","that","have","I","it","for","not","on","with","he","as","you","do","at",
        "this","but","his","by","from","they","we","say","her","she","or","an","will","my","one","all","would","there",
        "their","what","so","up","out","if","about","who","get","which","go","me","when","make","can","like","time","no",
        "just","him","know","take","people","into","year","your","good","some","could","them","see","other","than","then",
        "now","look","only","come","its","over","think","also","back","after","use","two","how","our","work","first","well",
        "way","even","new","want","because","any","these","give","day","most","us","hello","hi","hey","bye","thanks","thank",
        "please","sorry","excuse","welcome","great","awesome","amazing","perfect","nice","cool","love","miss","hope","happy",
        "morning","afternoon","evening","night","today","tomorrow","yesterday","week","month","minute","hour","ready","sure",
        "okay","ok","yes","yeah","yep","nope","maybe","actually","really","probably","definitely","especially","important",
        "different","possible","available","update","soon","later","already","still","never","always","sometimes","again",
        "here","where","why","much","many","more","very","too","enough","right","left","next","last","best","better","worse",
        "going","doing","coming","looking","waiting","working","trying","getting","making","taking","feeling","thinking",
        "keyboard","phone","message","email","photo","picture","video","music","friend","family","home","house","office",
        "meeting","project","report","password","number","code","bank","card","order","address","location","website","app",
        "download","install","settings","theme","color","light","dark","auto","font","size","emoji","search","send","call",
        "text","chat","reply","talk","speak","tell","ask","need","check","confirm","verify","account","login","sign","start",
        "stop","open","close","save","delete","edit","change","help","support","question","answer","problem","issue","fixed",
        "smooth","clean","design","dinner","lunch","breakfast","coffee","water","food","place","plan","plans","weekend","tonight",
        "don't","can't","won't","I'm","I've","I'll","I'd","you're","you've","you'll","that's","it's","didn't","doesn't",
        "isn't","wasn't","haven't","couldn't","wouldn't","shouldn't","we're","they're","let's","what's","here's","there's","who's"
    };

    private static final Set<String> FA_SET = new HashSet<>(Arrays.asList(FA_WORDS));
    private static final Set<String> EN_SET = new HashSet<>();
    private static final Map<String, String> FA_TYPOS = new HashMap<>();
    private static final Map<String, String> EN_TYPOS = new HashMap<>();
    private static final Map<String, String[]> FA_NEXT = new HashMap<>();
    private static final Map<String, String[]> EN_NEXT = new HashMap<>();

    // On-device lightweight personal memory (loaded once from SharedPreferences)
    private static final Map<String, Integer> USER_WORDS_FA = new LinkedHashMap<>();
    private static final Map<String, Integer> USER_WORDS_EN = new LinkedHashMap<>();
    private static final Map<String, List<String>> USER_NEXT_FA = new LinkedHashMap<>();
    private static final Map<String, List<String>> USER_NEXT_EN = new LinkedHashMap<>();
    private static boolean userMemoryLoaded = false;

    static {
        for (String w : EN_WORDS) EN_SET.add(w.toLowerCase(Locale.US));

        // Common Persian typos & missing ZWNJ fixes
        FA_TYPOS.put("سلم", "سلام");
        FA_TYPOS.put("سللم", "سلام");
        FA_TYPOS.put("سلاام", "سلام");
        FA_TYPOS.put("ممنن", "ممنون");
        FA_TYPOS.put("ممنوب", "ممنون");
        FA_TYPOS.put("مرس", "مرسی");
        FA_TYPOS.put("چطور", "چطوری");
        FA_TYPOS.put("میخوام", "می‌خوام");
        FA_TYPOS.put("میخواهم", "می‌خواهم");
        FA_TYPOS.put("میخوای", "می‌خوای");
        FA_TYPOS.put("میخواد", "می‌خواد");
        FA_TYPOS.put("میخوایم", "می‌خوایم");
        FA_TYPOS.put("میخواستم", "می‌خواستم");
        FA_TYPOS.put("نمیخوام", "نمی‌خوام");
        FA_TYPOS.put("میشه", "می‌شه");
        FA_TYPOS.put("میشود", "می‌شود");
        FA_TYPOS.put("نمیشه", "نمی‌شه");
        FA_TYPOS.put("نمیشود", "نمی‌شود");
        FA_TYPOS.put("میدونم", "می‌دونم");
        FA_TYPOS.put("میدانم", "می‌دانم");
        FA_TYPOS.put("نمیدونم", "نمی‌دونم");
        FA_TYPOS.put("نمیدانم", "نمی‌دانم");
        FA_TYPOS.put("میتونم", "می‌تونم");
        FA_TYPOS.put("میتوانم", "می‌توانم");
        FA_TYPOS.put("نمیتونم", "نمی‌تونم");
        FA_TYPOS.put("نمیتوانم", "نمی‌توانم");
        FA_TYPOS.put("میکنم", "می‌کنم");
        FA_TYPOS.put("میکنی", "می‌کنی");
        FA_TYPOS.put("میکنه", "می‌کنه");
        FA_TYPOS.put("میکنیم", "می‌کنیم");
        FA_TYPOS.put("میکنید", "می‌کنید");
        FA_TYPOS.put("نمیکنم", "نمی‌کنم");
        FA_TYPOS.put("میرم", "می‌رم");
        FA_TYPOS.put("میری", "می‌ری");
        FA_TYPOS.put("میره", "می‌ره");
        FA_TYPOS.put("میریم", "می‌ریم");
        FA_TYPOS.put("میام", "می‌آم");
        FA_TYPOS.put("میاد", "می‌آد");
        FA_TYPOS.put("میگم", "می‌گم");
        FA_TYPOS.put("میگی", "می‌گی");
        FA_TYPOS.put("میگه", "می‌گه");
        FA_TYPOS.put("میدم", "می‌دم");
        FA_TYPOS.put("میبینم", "می‌بینم");
        FA_TYPOS.put("میبینمت", "می‌بینمت");
        FA_TYPOS.put("میفرستم", "می‌فرستم");
        FA_TYPOS.put("ببخش", "ببخشید");
        FA_TYPOS.put("ببخشد", "ببخشید");
        FA_TYPOS.put("لطفا", "لطفاً");
        FA_TYPOS.put("حتما", "حتماً");
        FA_TYPOS.put("واقعا", "واقعاً");
        FA_TYPOS.put("تقریبا", "تقریباً");
        FA_TYPOS.put("اصلا", "اصلاً");
        FA_TYPOS.put("کاملا", "کاملاً");
        FA_TYPOS.put("فعلا", "فعلاً");
        FA_TYPOS.put("بعدا", "بعداً");
        FA_TYPOS.put("خدافظ", "خداحافظ");
        FA_TYPOS.put("خیل", "خیلی");
        FA_TYPOS.put("عاالی", "عالی");
        FA_TYPOS.put("باشع", "باشه");
        FA_TYPOS.put("متشکرمم", "متشکرم");
        FA_TYPOS.put("کیبرد", "کیبورد");
        FA_TYPOS.put("موبال", "موبایل");
        FA_TYPOS.put("انشاالله", "انشالله");

        // Common English typos & contractions
        EN_TYPOS.put("teh", "the");
        EN_TYPOS.put("hte", "the");
        EN_TYPOS.put("adn", "and");
        EN_TYPOS.put("nad", "and");
        EN_TYPOS.put("taht", "that");
        EN_TYPOS.put("waht", "what");
        EN_TYPOS.put("whta", "what");
        EN_TYPOS.put("wich", "which");
        EN_TYPOS.put("wher", "where");
        EN_TYPOS.put("helo", "hello");
        EN_TYPOS.put("hllo", "hello");
        EN_TYPOS.put("thnaks", "thanks");
        EN_TYPOS.put("thaks", "thanks");
        EN_TYPOS.put("thx", "thanks");
        EN_TYPOS.put("pls", "please");
        EN_TYPOS.put("plz", "please");
        EN_TYPOS.put("sry", "sorry");
        EN_TYPOS.put("becuase", "because");
        EN_TYPOS.put("bcuz", "because");
        EN_TYPOS.put("recieve", "receive");
        EN_TYPOS.put("definately", "definitely");
        EN_TYPOS.put("seperate", "separate");
        EN_TYPOS.put("untill", "until");
        EN_TYPOS.put("freind", "friend");
        EN_TYPOS.put("thier", "their");
        EN_TYPOS.put("wierd", "weird");
        EN_TYPOS.put("beleive", "believe");
        EN_TYPOS.put("tommorow", "tomorrow");
        EN_TYPOS.put("tomorow", "tomorrow");
        EN_TYPOS.put("keybord", "keyboard");
        EN_TYPOS.put("mesage", "message");
        EN_TYPOS.put("msg", "message");
        EN_TYPOS.put("dont", "don't");
        EN_TYPOS.put("cant", "can't");
        EN_TYPOS.put("wont", "won't");
        EN_TYPOS.put("im", "I'm");
        EN_TYPOS.put("ive", "I've");
        EN_TYPOS.put("ill", "I'll");
        EN_TYPOS.put("youre", "you're");
        EN_TYPOS.put("thats", "that's");
        EN_TYPOS.put("didnt", "didn't");
        EN_TYPOS.put("doesnt", "doesn't");
        EN_TYPOS.put("isnt", "isn't");
        EN_TYPOS.put("wasnt", "wasn't");
        EN_TYPOS.put("havent", "haven't");
        EN_TYPOS.put("couldnt", "couldn't");
        EN_TYPOS.put("wouldnt", "wouldn't");
        EN_TYPOS.put("shouldnt", "shouldn't");
        EN_TYPOS.put("alot", "a lot");
        EN_TYPOS.put("rly", "really");
        EN_TYPOS.put("prolly", "probably");

        // Rich Next-Word Predictions (Persian - 100+ conversational & formal bigrams)
        FA_NEXT.put("سلام", new String[]{"خوبی؟", "عزیزم", "چطوری؟"});
        FA_NEXT.put("درود", new String[]{"بر", "دوست", "عزیز"});
        FA_NEXT.put("خوبی", new String[]{"چطوری؟", "چه خبر؟", "عزیزم"});
        FA_NEXT.put("خوبی؟", new String[]{"چه خبر؟", "چطوری؟", "عزیزم"});
        FA_NEXT.put("خوبید", new String[]{"شما", "چه خبر؟", "ممنون"});
        FA_NEXT.put("خوبم", new String[]{"ممنون", "شکر", "تو"});
        FA_NEXT.put("چطوری", new String[]{"خوبی؟", "چه خبر؟", "عزیزم"});
        FA_NEXT.put("چطوری؟", new String[]{"چه خبر؟", "خوبی؟", "عزیزم"});
        FA_NEXT.put("چطورید", new String[]{"خوبید؟", "سلامت", "ممنون"});
        FA_NEXT.put("حالت", new String[]{"چطوره؟", "خوبه؟", "عزیزم"});
        FA_NEXT.put("حالتون", new String[]{"چطوره؟", "خوبه؟", "ممنون"});
        FA_NEXT.put("چه", new String[]{"خبر؟", "کار", "ساعتی"});
        FA_NEXT.put("صبح", new String[]{"بخیر", "زود", "امروز"});
        FA_NEXT.put("ظهر", new String[]{"بخیر", "امروز", "ناهار"});
        FA_NEXT.put("عصر", new String[]{"بخیر", "امروز", "فردا"});
        FA_NEXT.put("شب", new String[]{"بخیر", "خوش", "خوبی"});
        FA_NEXT.put("روز", new String[]{"بخیر", "خوبی", "خوش"});
        FA_NEXT.put("وقت", new String[]{"بخیر", "داری؟", "کردم"});
        FA_NEXT.put("خسته", new String[]{"نباشید", "نباشی", "شدم"});
        FA_NEXT.put("دستت", new String[]{"درد", "طلا", "ممنون"});
        FA_NEXT.put("درد", new String[]{"نکنه", "می‌کنه", "نداره"});
        FA_NEXT.put("دمت", new String[]{"گرم", "خیلی", "عزیزم"});
        FA_NEXT.put("ایول", new String[]{"عالیه", "دمت", "خیلی"});
        FA_NEXT.put("ممنون", new String[]{"عزیزم", "خیلی", "از"});
        FA_NEXT.put("ممنونم", new String[]{"عزیزم", "از", "خیلی"});
        FA_NEXT.put("مرسی", new String[]{"عزیزم", "خیلی", "فدات"});
        FA_NEXT.put("خیلی", new String[]{"ممنون", "خوب", "عالیه"});
        FA_NEXT.put("واقعاً", new String[]{"عالیه", "ممنون", "خوب"});
        FA_NEXT.put("خواهش", new String[]{"می‌کنم", "عزیزم", "دارم"});
        FA_NEXT.put("ببخشید", new String[]{"لطفاً", "دیر", "الان"});
        FA_NEXT.put("لطفاً", new String[]{"بفرست", "چک", "شماره"});
        FA_NEXT.put("حتماً", new String[]{"انجام", "می‌دم", "خبر"});
        FA_NEXT.put("باشه", new String[]{"حتماً", "عزیزم", "چشم"});
        FA_NEXT.put("چشم", new String[]{"حتماً", "الان", "عزیزم"});
        FA_NEXT.put("قربانت", new String[]{"عزیزم", "فدات", "ممنون"});
        FA_NEXT.put("قربونت", new String[]{"برم", "عزیزم", "فدات"});
        FA_NEXT.put("فدات", new String[]{"بشم", "عزیزم", "قربونت"});
        FA_NEXT.put("دوستت", new String[]{"دارم", "خیلی", "عزیزم"});
        FA_NEXT.put("مراقب", new String[]{"خودت", "باش", "باشید"});
        FA_NEXT.put("خودت", new String[]{"باش", "چطوری؟", "خوبی؟"});
        FA_NEXT.put("خودتون", new String[]{"باشید", "چطورید؟", "خوبید؟"});
        FA_NEXT.put("تولدت", new String[]{"مبارک", "عزیزم", "خیلی"});
        FA_NEXT.put("عیدت", new String[]{"مبارک", "عزیزم", "شما"});
        FA_NEXT.put("سال", new String[]{"نو", "مبارک", "جدید"});
        FA_NEXT.put("نو", new String[]{"مبارک", "باشه", "شده"});
        FA_NEXT.put("انشالله", new String[]{"فردا", "خیر", "بهتر"});
        FA_NEXT.put("خدا", new String[]{"حافظ", "شکر", "قوت"});
        FA_NEXT.put("خدایا", new String[]{"شکر", "کمک", "ممنون"});
        FA_NEXT.put("موفق", new String[]{"باشید", "باشی", "همیشه"});
        FA_NEXT.put("سلامت", new String[]{"باشید", "باشی", "و"});
        FA_NEXT.put("زنده", new String[]{"باشید", "باشی", "ممنون"});
        FA_NEXT.put("من", new String[]{"الان", "امروز", "می‌خوام"});
        FA_NEXT.put("منم", new String[]{"خوبم", "همینطور", "الان"});
        FA_NEXT.put("تو", new String[]{"چطوری؟", "کجایی؟", "خوبی؟"});
        FA_NEXT.put("شما", new String[]{"چطورید؟", "خوبید؟", "لطفاً"});
        FA_NEXT.put("ما", new String[]{"الان", "امروز", "داریم"});
        FA_NEXT.put("الان", new String[]{"می‌آم", "خونه‌ام", "ارسال"});
        FA_NEXT.put("امروز", new String[]{"ساعت", "می‌تونم", "خوب"});
        FA_NEXT.put("فردا", new String[]{"صبح", "ساعت", "می‌بینمت"});
        FA_NEXT.put("دیروز", new String[]{"گفتم", "رفتم", "بود"});
        FA_NEXT.put("کجا", new String[]{"هستی؟", "بریم؟", "رفتی؟"});
        FA_NEXT.put("کجایی", new String[]{"الان؟", "بیا", "عزیزم"});
        FA_NEXT.put("چیکار", new String[]{"می‌کنی؟", "کردی؟", "کنیم؟"});
        FA_NEXT.put("کی", new String[]{"می‌آی؟", "بریم؟", "رسیدی؟"});
        FA_NEXT.put("چرا", new String[]{"جواب", "نیومدی؟", "اینطوری"});
        FA_NEXT.put("چند", new String[]{"دقیقه", "ساعت", "نفر"});
        FA_NEXT.put("چقدر", new String[]{"خوب", "شد؟", "زمان"});
        FA_NEXT.put("ساعت", new String[]{"چند", "الان", "فردا"});
        FA_NEXT.put("دقیقه", new String[]{"دیگه", "پیش", "قبل"});
        FA_NEXT.put("می‌خوام", new String[]{"برم", "بیام", "بگم"});
        FA_NEXT.put("می‌خواستم", new String[]{"بگم", "بپرسم", "بیام"});
        FA_NEXT.put("می‌تونم", new String[]{"بیام", "کمک", "انجام"});
        FA_NEXT.put("نمی‌تونم", new String[]{"بیام", "برسم", "الان"});
        FA_NEXT.put("می‌دونم", new String[]{"چی", "ولی", "عزیزم"});
        FA_NEXT.put("نمی‌دونم", new String[]{"چرا", "چی", "والا"});
        FA_NEXT.put("می‌شه", new String[]{"لطفاً", "بفرستی؟", "فردا"});
        FA_NEXT.put("نمی‌شه", new String[]{"الان", "متاسفانه", "فردا"});
        FA_NEXT.put("رسیدم", new String[]{"خونه", "الان", "عزیزم"});
        FA_NEXT.put("بیا", new String[]{"بریم", "اینجا", "خونه"});
        FA_NEXT.put("بریم", new String[]{"بیرون", "کافه", "خونه"});
        FA_NEXT.put("شماره", new String[]{"کارت", "تلفن", "تماس"});
        FA_NEXT.put("کارت", new String[]{"بانکی", "رو", "بفرست"});
        FA_NEXT.put("لوکیشن", new String[]{"بفرست", "رو", "اینجا"});
        FA_NEXT.put("عکس", new String[]{"بفرست", "رو", "بگیر"});
        FA_NEXT.put("فایل", new String[]{"رو", "بفرست", "ارسال"});
        FA_NEXT.put("زنگ", new String[]{"بزن", "می‌زنم", "زدم"});
        FA_NEXT.put("پیام", new String[]{"بده", "دادم", "بفرست"});
        FA_NEXT.put("جواب", new String[]{"بده", "می‌دم", "ندادی"});
        FA_NEXT.put("پاسخ", new String[]{"بدید", "بده", "شما"});
        FA_NEXT.put("خبر", new String[]{"بده", "می‌دم", "تازه"});
        FA_NEXT.put("اطلاع", new String[]{"بدید", "بده", "می‌دم"});
        FA_NEXT.put("هماهنگ", new String[]{"می‌کنم", "کنیم", "شد"});
        FA_NEXT.put("ارسال", new String[]{"کردم", "شد", "می‌کنم"});
        FA_NEXT.put("انجام", new String[]{"شد", "می‌دم", "دادم"});
        FA_NEXT.put("آماده", new String[]{"هستم", "شد", "است"});
        FA_NEXT.put("منتظر", new String[]{"خبرت", "پاسخ", "تماس"});
        FA_NEXT.put("منتظرم", new String[]{"عزیزم", "بیا", "خبر"});
        FA_NEXT.put("قرار", new String[]{"بذاریم", "فردا", "ساعت"});
        FA_NEXT.put("کار", new String[]{"دارم", "می‌کنم", "تموم"});
        FA_NEXT.put("مشکلی", new String[]{"نیست", "نداره", "پیش"});
        FA_NEXT.put("هیچ", new String[]{"مشکلی", "چیزی", "وقت"});
        FA_NEXT.put("همه", new String[]{"چی", "خوب", "چیز"});
        FA_NEXT.put("هر", new String[]{"چی", "وقت", "کجا"});
        FA_NEXT.put("به", new String[]{"زودی", "نظرم", "امید"});
        FA_NEXT.put("در", new String[]{"مورد", "خدمتم", "حال"});
        FA_NEXT.put("برای", new String[]{"فردا", "امروز", "شما"});
        FA_NEXT.put("از", new String[]{"شما", "اینکه", "صبح"});
        FA_NEXT.put("امیدوارم", new String[]{"خوب", "همیشه", "زود"});

        // Rich Next-Word Predictions (English - 70+ everyday bigrams)
        EN_NEXT.put("hello", new String[]{"there", "everyone", "friend"});
        EN_NEXT.put("hi", new String[]{"there", "how", "everyone"});
        EN_NEXT.put("hey", new String[]{"there", "how", "what's"});
        EN_NEXT.put("good", new String[]{"morning", "night", "idea"});
        EN_NEXT.put("great", new String[]{"idea", "job", "thanks"});
        EN_NEXT.put("happy", new String[]{"birthday", "new", "to"});
        EN_NEXT.put("thank", new String[]{"you", "you!", "so"});
        EN_NEXT.put("thanks", new String[]{"so", "a lot", "again"});
        EN_NEXT.put("please", new String[]{"let", "send", "check"});
        EN_NEXT.put("sorry", new String[]{"for", "about", "I"});
        EN_NEXT.put("excuse", new String[]{"me", "me,", "my"});
        EN_NEXT.put("how", new String[]{"are", "about", "much"});
        EN_NEXT.put("what", new String[]{"are", "do", "about"});
        EN_NEXT.put("what's", new String[]{"up?", "new?", "the"});
        EN_NEXT.put("where", new String[]{"are", "is", "do"});
        EN_NEXT.put("when", new String[]{"are", "do", "is"});
        EN_NEXT.put("why", new String[]{"not?", "did", "are"});
        EN_NEXT.put("are", new String[]{"you", "we", "they"});
        EN_NEXT.put("do", new String[]{"you", "we", "not"});
        EN_NEXT.put("did", new String[]{"you", "it", "they"});
        EN_NEXT.put("can", new String[]{"you", "I", "we"});
        EN_NEXT.put("could", new String[]{"you", "we", "be"});
        EN_NEXT.put("would", new String[]{"you", "like", "be"});
        EN_NEXT.put("will", new String[]{"be", "do", "you"});
        EN_NEXT.put("should", new String[]{"we", "be", "I"});
        EN_NEXT.put("i", new String[]{"am", "will", "think"});
        EN_NEXT.put("i'm", new String[]{"good", "on", "ready"});
        EN_NEXT.put("i've", new String[]{"been", "got", "already"});
        EN_NEXT.put("i'll", new String[]{"be", "let", "send"});
        EN_NEXT.put("you", new String[]{"are", "can", "too"});
        EN_NEXT.put("you're", new String[]{"welcome", "right", "the"});
        EN_NEXT.put("we", new String[]{"can", "are", "should"});
        EN_NEXT.put("we're", new String[]{"going", "ready", "almost"});
        EN_NEXT.put("they", new String[]{"are", "will", "have"});
        EN_NEXT.put("it's", new String[]{"okay", "great", "not"});
        EN_NEXT.put("that's", new String[]{"great", "awesome", "true"});
        EN_NEXT.put("don't", new String[]{"worry", "know", "forget"});
        EN_NEXT.put("can't", new String[]{"wait", "make", "believe"});
        EN_NEXT.put("won't", new String[]{"be", "work", "take"});
        EN_NEXT.put("see", new String[]{"you", "ya", "what"});
        EN_NEXT.put("talk", new String[]{"to", "soon", "later"});
        EN_NEXT.put("call", new String[]{"me", "you", "back"});
        EN_NEXT.put("text", new String[]{"me", "you", "later"});
        EN_NEXT.put("send", new String[]{"me", "it", "the"});
        EN_NEXT.put("let", new String[]{"me", "us", "you"});
        EN_NEXT.put("let's", new String[]{"go", "do", "meet"});
        EN_NEXT.put("going", new String[]{"to", "well", "out"});
        EN_NEXT.put("want", new String[]{"to", "some", "me"});
        EN_NEXT.put("need", new String[]{"to", "help", "some"});
        EN_NEXT.put("like", new String[]{"to", "it", "this"});
        EN_NEXT.put("love", new String[]{"you", "it", "this"});
        EN_NEXT.put("miss", new String[]{"you", "it", "this"});
        EN_NEXT.put("hope", new String[]{"you", "so", "everything"});
        EN_NEXT.put("think", new String[]{"so", "about", "it's"});
        EN_NEXT.put("know", new String[]{"what", "if", "how"});
        EN_NEXT.put("no", new String[]{"problem", "worries", "way"});
        EN_NEXT.put("of", new String[]{"course", "the", "all"});
        EN_NEXT.put("on", new String[]{"my", "the", "time"});
        EN_NEXT.put("in", new String[]{"a", "the", "touch"});
        EN_NEXT.put("at", new String[]{"the", "home", "work"});
        EN_NEXT.put("for", new String[]{"the", "you", "sure"});
        EN_NEXT.put("to", new String[]{"the", "be", "see"});
        EN_NEXT.put("with", new String[]{"you", "me", "the"});
        EN_NEXT.put("about", new String[]{"it", "that", "the"});
        EN_NEXT.put("just", new String[]{"a", "wanted", "got"});
        EN_NEXT.put("really", new String[]{"good", "appreciate", "nice"});
        EN_NEXT.put("very", new String[]{"good", "much", "nice"});
        EN_NEXT.put("so", new String[]{"much", "good", "sorry"});
        EN_NEXT.put("my", new String[]{"way", "friend", "phone"});
        EN_NEXT.put("your", new String[]{"time", "help", "day"});
        EN_NEXT.put("have", new String[]{"a", "to", "you"});
        EN_NEXT.put("a", new String[]{"great", "good", "lot"});
    }

    public static synchronized void loadUserMemory(Context ctx) {
        if (userMemoryLoaded || ctx == null) return;
        userMemoryLoaded = true;
        try {
            SharedPreferences sp = ctx.getSharedPreferences("ios27_word_memory", Context.MODE_PRIVATE);
            parseUserWords(sp.getString("words_fa", ""), USER_WORDS_FA);
            parseUserWords(sp.getString("words_en", ""), USER_WORDS_EN);
            parseUserBigrams(sp.getString("bigrams_fa", ""), USER_NEXT_FA);
            parseUserBigrams(sp.getString("bigrams_en", ""), USER_NEXT_EN);
        } catch (Throwable ignored) {}
    }

    private static void parseUserWords(String raw, Map<String, Integer> target) {
        if (raw == null || raw.isEmpty()) return;
        String[] entries = raw.split("[|]");
        for (String e : entries) {
            int sep = e.lastIndexOf(':');
            if (sep > 0) {
                String w = e.substring(0, sep);
                try {
                    int cnt = Integer.parseInt(e.substring(sep + 1));
                    target.put(w, cnt);
                } catch (Throwable ignored) {}
            }
        }
    }

    private static void parseUserBigrams(String raw, Map<String, List<String>> target) {
        if (raw == null || raw.isEmpty()) return;
        String[] entries = raw.split("[|]");
        for (String e : entries) {
            int sep = e.indexOf('=');
            if (sep > 0 && sep + 1 < e.length()) {
                String k = e.substring(0, sep);
                String[] vals = e.substring(sep + 1).split(",");
                List<String> list = new ArrayList<>();
                for (String v : vals) {
                    if (!v.isEmpty() && !list.contains(v)) list.add(v);
                }
                if (!list.isEmpty()) target.put(k, list);
            }
        }
    }

    public static synchronized void learnWord(Context ctx, String prevWord, String word, boolean isFa) {
        if (ctx == null || word == null) return;
        String w = stripTrailingPunct(word.trim());
        if (w.length() < 2 || w.length() > 28) return;
        if (isFa) w = normalizePersian(w);
        Map<String, Integer> wMap = isFa ? USER_WORDS_FA : USER_WORDS_EN;
        String wKey = isFa ? w : w.toLowerCase(Locale.US);
        Integer old = wMap.get(wKey);
        wMap.put(wKey, old == null ? 1 : Math.min(999, old + 1));
        if (wMap.size() > 220) {
            String firstKey = wMap.keySet().iterator().next();
            wMap.remove(firstKey);
        }

        if (prevWord != null && !prevWord.trim().isEmpty()) {
            String p = stripTrailingPunct(prevWord.trim());
            if (p.length() >= 1 && p.length() <= 24) {
                String pKey = isFa ? normalizePersian(p) : p.toLowerCase(Locale.US);
                if (!pKey.equals(wKey)) {
                    Map<String, List<String>> bMap = isFa ? USER_NEXT_FA : USER_NEXT_EN;
                    List<String> list = bMap.get(pKey);
                    if (list == null) {
                        list = new ArrayList<>();
                        bMap.put(pKey, list);
                    }
                    list.remove(w);
                    list.add(0, w);
                    while (list.size() > 3) list.remove(list.size() - 1);
                    if (bMap.size() > 160) {
                        String firstBk = bMap.keySet().iterator().next();
                        bMap.remove(firstBk);
                    }
                }
            }
        }

        try {
            SharedPreferences sp = ctx.getSharedPreferences("ios27_word_memory", Context.MODE_PRIVATE);
            StringBuilder wb = new StringBuilder();
            for (Map.Entry<String, Integer> en : wMap.entrySet()) {
                if (wb.length() > 0) wb.append('|');
                wb.append(en.getKey()).append(':').append(en.getValue());
            }
            Map<String, List<String>> bMap = isFa ? USER_NEXT_FA : USER_NEXT_EN;
            StringBuilder bb = new StringBuilder();
            for (Map.Entry<String, List<String>> en : bMap.entrySet()) {
                if (bb.length() > 0) bb.append('|');
                bb.append(en.getKey()).append('=');
                List<String> vals = en.getValue();
                for (int i = 0; i < vals.size(); i++) {
                    if (i > 0) bb.append(',');
                    bb.append(vals.get(i));
                }
            }
            sp.edit()
                .putString(isFa ? "words_fa" : "words_en", wb.toString())
                .putString(isFa ? "bigrams_fa" : "bigrams_en", bb.toString())
                .apply();
        } catch (Throwable ignored) {}
    }

    private static String stripTrailingPunct(String s) {
        if (s == null) return "";
        int end = s.length();
        while (end > 0) {
            char c = s.charAt(end - 1);
            if (c == '.' || c == ',' || c == '،' || c == '؟' || c == '?' || c == '!' || c == '؛' || c == ':' || c == ')' || c == '»') {
                end--;
            } else {
                break;
            }
        }
        return s.substring(0, end);
    }

    private static String stripZwnj(String s) {
        if (s == null) return "";
        return s.replace("‌", "");
    }

    public static List<String> getSuggestions(String currentWord, String prevWord, boolean isFa) {
        List<String> out = new ArrayList<>();
        String[] dict = isFa ? FA_WORDS : EN_WORDS;

        // Next-word prediction mode (cursor is at start or after space/punctuation)
        if (currentWord == null || currentWord.trim().isEmpty()) {
            if (prevWord != null && !prevWord.trim().isEmpty()) {
                String rawPrev = prevWord.trim();
                String pExact = isFa ? normalizePersian(rawPrev) : rawPrev.toLowerCase(Locale.US);
                String pClean = stripTrailingPunct(pExact);

                // 1. User's personal learned next words first
                Map<String, List<String>> uNext = isFa ? USER_NEXT_FA : USER_NEXT_EN;
                List<String> uList = uNext.get(pClean);
                if (uList != null) {
                    for (String n : uList) {
                        if (!out.contains(n)) out.add(n);
                        if (out.size() >= 3) return out;
                    }
                }

                // 2. Built-in Persian/English bigram predictions
                Map<String, String[]> nextMap = isFa ? FA_NEXT : EN_NEXT;
                String[] next = nextMap.get(pExact);
                if (next == null && !pClean.equals(pExact)) next = nextMap.get(pClean);
                if (next != null) {
                    for (String n : next) {
                        if (!out.contains(n)) out.add(n);
                        if (out.size() >= 3) return out;
                    }
                }
            }
            return out;
        }

        String w = currentWord.trim();
        String lower = isFa ? normalizePersian(w) : w.toLowerCase(Locale.US);
        String lowerNoZwnj = isFa ? stripZwnj(lower) : lower;

        // 1. Direct typo / ZWNJ dictionary hit first
        String typoFix = isFa ? FA_TYPOS.get(lower) : EN_TYPOS.get(lower);
        if (typoFix == null && isFa) typoFix = FA_TYPOS.get(lowerNoZwnj);
        if (typoFix != null && !typoFix.equals(w)) {
            out.add(matchCase(w, typoFix, isFa));
        }

        // 2. User's personal learned words matching prefix (highest frequency first)
        Map<String, Integer> uWords = isFa ? USER_WORDS_FA : USER_WORDS_EN;
        if (!uWords.isEmpty() && out.size() < 3) {
            String bestU = null;
            int bestCnt = -1;
            for (Map.Entry<String, Integer> en : uWords.entrySet()) {
                String cand = en.getKey();
                boolean matches = cand.startsWith(lower) || (isFa && stripZwnj(cand).startsWith(lowerNoZwnj));
                if (matches && !cand.equals(lower)) {
                    String formatted = matchCase(w, cand, isFa);
                    if (!out.contains(formatted) && en.getValue() > bestCnt) {
                        bestU = formatted;
                        bestCnt = en.getValue();
                    }
                }
            }
            if (bestU != null) out.add(bestU);
        }

        // 3. Exact & ZWNJ-tolerant prefix matches from dictionary
        for (String candidate : dict) {
            String cLow = isFa ? normalizePersian(candidate) : candidate.toLowerCase(Locale.US);
            boolean prefixHit = cLow.startsWith(lower) || (isFa && stripZwnj(cLow).startsWith(lowerNoZwnj));
            if (prefixHit && !cLow.equals(lower)) {
                String formatted = matchCase(w, candidate, isFa);
                if (!out.contains(formatted)) {
                    out.add(formatted);
                    if (out.size() >= 3) return out;
                }
            }
        }

        // 4. Fuzzy spell-check (Levenshtein edit distance <= 2)
        if (w.length() >= 2 && out.size() < 3) {
            int maxDist = w.length() <= 3 ? 1 : 2;
            String best1 = null, best2 = null;
            int d1 = 99, d2 = 99;
            for (String candidate : dict) {
                String cLow = isFa ? normalizePersian(candidate) : candidate.toLowerCase(Locale.US);
                if (Math.abs(cLow.length() - lower.length()) > maxDist) continue;
                int dist = editDistance(lower, cLow);
                if (dist > 0 && dist <= maxDist) {
                    String formatted = matchCase(w, candidate, isFa);
                    if (out.contains(formatted)) continue;
                    if (dist < d1) {
                        best2 = best1; d2 = d1;
                        best1 = formatted; d1 = dist;
                    } else if (dist < d2) {
                        best2 = formatted; d2 = dist;
                    }
                }
            }
            if (best1 != null && out.size() < 3) out.add(best1);
            if (best2 != null && out.size() < 3) out.add(best2);
        }

        return out;
    }

    public static String normalizePersian(String s) {
        if (s == null) return "";
        return s.replace('ي', 'ی').replace('ك', 'ک').replace('ة', 'ه');
    }

    private static String collapseRepeats(String s) {
        if (s == null || s.length() < 3) return s;
        StringBuilder sb = new StringBuilder();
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

    public static String getAutoCorrection(String word, boolean isFa) {
        if (word == null) return null;
        String w = word.trim();
        if (w.length() < 2) return null;
        String lower = isFa ? normalizePersian(w) : w.toLowerCase(Locale.US);

        if (isFa ? FA_SET.contains(lower) : EN_SET.contains(lower)) {
            return null;
        }

        String direct = isFa ? FA_TYPOS.get(lower) : EN_TYPOS.get(lower);
        if (direct != null && !direct.equals(w)) {
            return matchCase(w, direct, isFa);
        }

        if (isFa) {
            String collapsed = collapseRepeats(lower);
            StringBuilder single = new StringBuilder();
            for (int i = 0; i < lower.length(); i++) {
                if (i == 0 || lower.charAt(i) != lower.charAt(i - 1)) single.append(lower.charAt(i));
            }
            String s1 = single.toString();
            if (!s1.equals(lower) && FA_SET.contains(s1)) return s1;
            if (!collapsed.equals(lower) && FA_SET.contains(collapsed)) return collapsed;
            String collapsedTypo = FA_TYPOS.get(s1);
            if (collapsedTypo != null) return collapsedTypo;
        }

        int minFuzzyLen = isFa ? 6 : 5;
        if (lower.length() >= minFuzzyLen) {
            String[] dict = isFa ? FA_WORDS : EN_WORDS;
            String best = null;
            int matches = 0;
            for (String candidate : dict) {
                String cLow = isFa ? normalizePersian(candidate) : candidate.toLowerCase(Locale.US);
                if (Math.abs(cLow.length() - lower.length()) > 1) continue;
                if (editDistance(lower, cLow) == 1) {
                    best = matchCase(w, candidate, isFa);
                    matches++;
                    if (matches > 1) return null;
                }
            }
            return best;
        }
        return null;
    }

    private static String matchCase(String typed, String replacement, boolean isFa) {
        if (isFa || typed.isEmpty() || replacement.isEmpty()) return replacement;
        if (Character.isUpperCase(typed.charAt(0)) && Character.isLowerCase(replacement.charAt(0))) {
            return Character.toUpperCase(replacement.charAt(0)) + replacement.substring(1);
        }
        return replacement;
    }

    private static int editDistance(String a, String b) {
        int n = a.length(), m = b.length();
        int[][] dp = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) dp[i][0] = i;
        for (int j = 0; j <= m; j++) dp[0][j] = j;
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int v = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    v = Math.min(v, dp[i - 2][j - 2] + 1);
                }
                dp[i][j] = v;
            }
        }
        return dp[n][m];
    }

    public static List<String> matchSwipe(String rawPath, boolean isFa) {
        List<String> out = new ArrayList<>();
        if (rawPath == null || rawPath.length() < 2) return out;
        String path = isFa ? normalizePersian(rawPath) : rawPath.toLowerCase(Locale.US);
        path = stripZwnj(path);
        if (path.length() < 2) return out;

        char firstC = path.charAt(0);
        char lastC = path.charAt(path.length() - 1);

        List<String> pool = new ArrayList<>();
        Map<String, Integer> uWords = isFa ? USER_WORDS_FA : USER_WORDS_EN;
        for (String uw : uWords.keySet()) pool.add(uw);
        String[] dict = isFa ? FA_WORDS : EN_WORDS;
        for (String dw : dict) pool.add(dw);

        String best1 = null, best2 = null, best3 = null;
        int s1 = -9999, s2 = -9999, s3 = -9999;

        for (String cand : pool) {
            String cNorm = isFa ? stripZwnj(normalizePersian(cand)) : cand.toLowerCase(Locale.US);
            int len = cNorm.length();
            if (len < 2) continue;

            // Must start near first swiped key and end near last swiped key
            boolean startExact = cNorm.charAt(0) == firstC;
            boolean endExact = cNorm.charAt(len - 1) == lastC;
            boolean startNear = startExact || (path.length() >= 2 && cNorm.charAt(0) == path.charAt(1));
            boolean endNear = endExact || (path.length() >= 2 && cNorm.charAt(len - 1) == path.charAt(path.length() - 2));
            if (!startNear || !endNear) continue;

            // Count ordered subsequence match inside swiped path
            int pi = 0;
            int matched = 0;
            for (int ci = 0; ci < len; ci++) {
                char target = cNorm.charAt(ci);
                int found = path.indexOf(target, pi);
                if (found >= 0) {
                    matched++;
                    pi = found + 1;
                }
            }
            // Require strong coverage of the candidate's letters
            if (matched < len - 1 && (float) matched / len < 0.72f) continue;

            int score = matched * 30;
            if (startExact) score += 45;
            if (endExact) score += 45;
            if (matched == len) score += 50;
            score -= Math.abs(path.length() - len) * 6;
            score -= (len - matched) * 35;
            if (uWords.containsKey(isFa ? normalizePersian(cand) : cand.toLowerCase(Locale.US))) {
                score += 18;
            }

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

        if (best1 != null) out.add(best1);
        if (best2 != null) out.add(best2);
        if (best3 != null) out.add(best3);
        return out;
    }
}
