package com.ios27.liquidkeyboard;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent 10-item clipboard manager with permanent pinning:
 * - Holds up to 10 copied texts.
 * - Pinned items are NEVER auto-evicted and stay grouped at the top.
 * - Unpinned items remain in memory until pushed out by newer copies once capacity (10) is full.
 */
public final class ClipboardStore {

    public static final int MAX_ITEMS = 10;
    private static final int MAX_TEXT_LEN = 4000;
    private static final String PREF_NAME = "ios27_clipboard_store";
    private static final String KEY_ITEMS = "items_v1";

    public static final class ClipItem {
        public final String text;
        public boolean pinned;
        public long timestamp;

        public ClipItem(String text, boolean pinned, long timestamp) {
            this.text = text;
            this.pinned = pinned;
            this.timestamp = timestamp;
        }
    }

    private final SharedPreferences prefs;
    private final List<ClipItem> items = new ArrayList<>();

    public ClipboardStore(Context ctx) {
        prefs = ctx.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        load();
    }

    private synchronized void load() {
        items.clear();
        String raw = prefs.getString(KEY_ITEMS, "");
        if (raw == null || raw.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && items.size() < MAX_ITEMS; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String t = o.optString("t", "");
                if (t.isEmpty()) continue;
                boolean p = o.optBoolean("p", false);
                long ts = o.optLong("ts", System.currentTimeMillis());
                items.add(new ClipItem(t, p, ts));
            }
            reorderPinnedFirst();
        } catch (Throwable ignored) {}
    }

    private synchronized void save() {
        try {
            JSONArray arr = new JSONArray();
            for (ClipItem item : items) {
                JSONObject o = new JSONObject();
                o.put("t", item.text);
                o.put("p", item.pinned);
                o.put("ts", item.timestamp);
                arr.put(o);
            }
            prefs.edit().putString(KEY_ITEMS, arr.toString()).apply();
        } catch (Throwable ignored) {}
    }

    private void reorderPinnedFirst() {
        List<ClipItem> pinned = new ArrayList<>();
        List<ClipItem> unpinned = new ArrayList<>();
        for (ClipItem it : items) {
            if (it.pinned) pinned.add(it);
            else unpinned.add(it);
        }
        items.clear();
        items.addAll(pinned);
        items.addAll(unpinned);
    }

    public synchronized List<ClipItem> getItems() {
        return new ArrayList<>(items);
    }

    public synchronized int size() {
        return items.size();
    }

    public synchronized boolean addClip(String rawText) {
        if (rawText == null) return false;
        String text = rawText.trim();
        if (text.isEmpty()) return false;
        if (text.length() > MAX_TEXT_LEN) text = text.substring(0, MAX_TEXT_LEN);

        long now = System.currentTimeMillis();
        // Check duplicate
        for (int i = 0; i < items.size(); i++) {
            ClipItem existing = items.get(i);
            if (existing.text.equals(text)) {
                existing.timestamp = now;
                if (!existing.pinned) {
                    items.remove(i);
                    int insertPos = countPinned();
                    items.add(insertPos, existing);
                }
                save();
                return false;
            }
        }

        // If all 10 slots are pinned, protect pinned items and do not overwrite them
        int pinnedCount = countPinned();
        if (pinnedCount >= MAX_ITEMS) {
            return false;
        }

        // Insert newest unpinned right after pinned entries
        items.add(pinnedCount, new ClipItem(text, false, now));

        // Evict oldest unpinned entries until total <= MAX_ITEMS
        while (items.size() > MAX_ITEMS) {
            boolean removed = false;
            for (int i = items.size() - 1; i >= 0; i--) {
                if (!items.get(i).pinned) {
                    items.remove(i);
                    removed = true;
                    break;
                }
            }
            if (!removed) break;
        }

        save();
        return true;
    }

    public synchronized void togglePin(int index) {
        if (index < 0 || index >= items.size()) return;
        ClipItem it = items.get(index);
        it.pinned = !it.pinned;
        it.timestamp = System.currentTimeMillis();
        reorderPinnedFirst();
        save();
    }

    public synchronized void deleteAt(int index) {
        if (index < 0 || index >= items.size()) return;
        items.remove(index);
        save();
    }

    public synchronized void clearUnpinned() {
        for (int i = items.size() - 1; i >= 0; i--) {
            if (!items.get(i).pinned) items.remove(i);
        }
        save();
    }

    private int countPinned() {
        int c = 0;
        for (ClipItem it : items) if (it.pinned) c++;
        return c;
    }
}
