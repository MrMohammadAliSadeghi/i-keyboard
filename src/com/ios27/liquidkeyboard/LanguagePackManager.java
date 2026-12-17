package com.ios27.liquidkeyboard;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPOutputStream;

/**
 * On-demand downloadable smart dictionary pack manager.
 * Keeps APK lightweight (only Persian & English bundled) while letting users
 * download compact (~70-95 KB) 20,000-word statistical prediction packs for 27+ world languages.
 */
public final class LanguagePackManager {

    private static final int MAX_WORDS_PER_PACK = 20000;
    private static final String BASE_URL = "https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/";
    private static final ExecutorService DL_EXEC = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Set<String> IN_PROGRESS = Collections.synchronizedSet(new HashSet<String>());

    public interface DownloadCallback {
        void onComplete(String lang, boolean success, String errorMsg);
    }

    public static boolean isBuiltIn(String lang) {
        return "fa".equals(lang) || "en".equals(lang);
    }

    public static boolean hasDownloadablePack(String lang) {
        if (lang == null || isBuiltIn(lang) || "ku".equals(lang)) return false;
        return getRemoteFileSuffix(lang) != null;
    }

    private static String getRemoteFileSuffix(String lang) {
        switch (lang) {
            case "ur":
            case "hi":
            case "hy":
                return "_full.txt";
            case "ar":
            case "tr":
            case "de":
            case "fr":
            case "es":
            case "it":
            case "pt":
            case "ru":
            case "uk":
            case "nl":
            case "pl":
            case "sv":
            case "no":
            case "da":
            case "fi":
            case "cs":
            case "ro":
            case "hu":
            case "el":
            case "he":
            case "ko":
            case "id":
            case "vi":
            case "ka":
                return "_50k.txt";
            default:
                return null;
        }
    }

    public static File getDownloadedPackFile(Context ctx, String lang) {
        File dir = new File(ctx.getApplicationContext().getFilesDir(), "lm");
        return new File(dir, lang + "_u.gz");
    }

    public static boolean isDownloaded(Context ctx, String lang) {
        if (ctx == null || lang == null) return false;
        if (isBuiltIn(lang)) return true;
        File f = getDownloadedPackFile(ctx, lang);
        return f.exists() && f.length() > 256;
    }

    public static boolean isDownloading(String lang) {
        return IN_PROGRESS.contains(lang);
    }

    public static long getPackSizeKb(Context ctx, String lang) {
        File f = getDownloadedPackFile(ctx, lang);
        if (!f.exists()) return 0;
        return Math.max(1, f.length() / 1024);
    }

    public static boolean deletePack(Context ctx, String lang) {
        if (ctx == null || lang == null || isBuiltIn(lang)) return false;
        File f = getDownloadedPackFile(ctx, lang);
        boolean ok = !f.exists() || f.delete();
        RealtimeLanguageEngine.unloadLanguage(lang);
        return ok;
    }

    public static void downloadPackAsync(Context ctx, String lang, DownloadCallback callback) {
        if (ctx == null || !hasDownloadablePack(lang)) {
            if (callback != null) MAIN.post(() -> callback.onComplete(lang, false, "Not available"));
            return;
        }
        if (!IN_PROGRESS.add(lang)) return;

        final Context appCtx = ctx.getApplicationContext();
        DL_EXEC.execute(() -> {
            boolean success = false;
            String err = null;
            HttpURLConnection conn = null;
            try {
                String suf = getRemoteFileSuffix(lang);
                URL url = new URL(BASE_URL + lang + "/" + lang + suf);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(20000);
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "i-keyboard/1.9");

                int code = conn.getResponseCode();
                if (code != 200) {
                    err = "HTTP " + code;
                } else {
                    LinkedHashMap<String, Long> counts = new LinkedHashMap<>(MAX_WORDS_PER_PACK);
                    try (InputStream is = conn.getInputStream();
                         BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8), 16384)) {
                        String line;
                        while ((line = br.readLine()) != null && counts.size() < MAX_WORDS_PER_PACK) {
                            int sp = line.indexOf(' ');
                            if (sp <= 0) sp = line.indexOf('\t');
                            if (sp <= 0 || sp + 1 >= line.length()) continue;
                            String w = line.substring(0, sp).trim();
                            if (w.length() < 2 || w.length() > 24 || containsInvalidChars(w)) continue;
                            long cnt;
                            try {
                                cnt = Long.parseLong(line.substring(sp + 1).trim());
                            } catch (Throwable ignored) {
                                continue;
                            }
                            if (cnt <= 0) continue;
                            Long prev = counts.get(w);
                            counts.put(w, prev == null ? cnt : prev + cnt);
                        }
                    }

                    if (counts.size() >= 100) {
                        List<Map.Entry<String, Long>> entries = new ArrayList<>(counts.entrySet());
                        Collections.sort(entries, (a, b) -> Long.compare(b.getValue(), a.getValue()));
                        double maxLog = Math.log1p(entries.get(0).getValue());
                        double minLog = Math.log1p(Math.max(1L, entries.get(entries.size() - 1).getValue()));
                        double span = Math.max(1e-6, maxLog - minLog);

                        File dest = getDownloadedPackFile(appCtx, lang);
                        File parent = dest.getParentFile();
                        if (parent != null && !parent.exists()) parent.mkdirs();
                        File tmp = new File(parent, lang + "_u.gz.tmp");

                        try (BufferedWriter bw = new BufferedWriter(
                                new OutputStreamWriter(new GZIPOutputStream(new FileOutputStream(tmp)), StandardCharsets.UTF_8), 16384)) {
                            for (Map.Entry<String, Long> en : entries) {
                                double norm = (Math.log1p(en.getValue()) - minLog) / span;
                                int score = Math.max(1, Math.min(255, (int) Math.round(1.0 + norm * 254.0)));
                                bw.write(en.getKey());
                                bw.write('\t');
                                bw.write(Integer.toString(score));
                                bw.write('\n');
                            }
                            bw.flush();
                        }

                        if (dest.exists()) dest.delete();
                        if (tmp.renameTo(dest)) {
                            success = true;
                            RealtimeLanguageEngine.reloadLanguageAsync(appCtx, lang);
                        } else {
                            tmp.delete();
                            err = "Save failed";
                        }
                    } else {
                        err = "Empty dictionary";
                    }
                }
            } catch (Throwable t) {
                err = t.getMessage() != null ? t.getMessage() : "Network error";
            } finally {
                if (conn != null) conn.disconnect();
                IN_PROGRESS.remove(lang);
            }

            final boolean okFinal = success;
            final String errFinal = err;
            if (callback != null) {
                MAIN.post(() -> callback.onComplete(lang, okFinal, errFinal));
            }
        });
    }

    private static boolean containsInvalidChars(String w) {
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (Character.isDigit(c)) return true;
            if (c == '.' || c == ',' || c == '!' || c == '?' || c == ';' || c == ':'
                    || c == '"' || c == '(' || c == ')' || c == '[' || c == ']'
                    || c == '/' || c == '\\' || c == '@' || c == '#' || c == '$'
                    || c == '%' || c == '^' || c == '&' || c == '*' || c == '+'
                    || c == '=' || c == '<' || c == '>' || c == '|' || c == '~') {
                return true;
            }
        }
        return false;
    }
}
