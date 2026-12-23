package com.sojib.meghghor;

import android.os.Environment;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

/**
 * মেঘ AI: an assistant made only for this app.
 * Offline it understands Bangla and English questions about Meghghor, finds files and runs the app's tools.
 * With a free Gemini key (Settings) it can also answer anything, still briefed on Meghghor and your live stats.
 */
public class Ai {
    static class Reply { String text; final List<String[]> actions = new ArrayList<>(); final List<Db.F> files = new ArrayList<>(); }
    static final List<String[]> history = new ArrayList<>(); // {role, text}

    // ------------------------------------------------------------------ built-in knowledge
    static boolean has(String q, String... ks) { for (String k : ks) if (q.contains(k)) return true; return false; }

    static Reply offline(MainActivity a, String raw) {
        String q = raw.toLowerCase(Locale.ROOT).trim();
        Reply r = new Reply();
        Db db = Db.get(a);
        long[] cs = db.cloudStats();
        boolean en = L.en;

        if (has(q, "হ্যালো", "হাই", "সালাম", "আসসালামু", "hello", "hi ", "hey") || q.equals("hi")) {
            r.text = en ? "Hi! I'm Megh AI. I can find your files, free up space, start a backup or explain any feature. What do you need?"
                    : "আসসালামু আলাইকুম! আমি মেঘ AI। ফাইল খুঁজে দিতে, জায়গা খালি করতে, ব্যাকআপ চালাতে বা যেকোনো ফিচার বুঝিয়ে দিতে পারি। কী লাগবে?";
            suggest(r); return r;
        }
        // find files
        if (has(q, "খুঁজ", "খোঁজ", "কোথায়", "find", "search", "where is", "where's")) {
            String term = q.replaceAll("(খুঁজে দাও|খুঁজে দিন|খুঁজুন|খুঁজো|খোঁজো|খোঁজ|খুঁজ|কোথায়|আমার|ফাইলটা|ফাইলটি|ফাইল|টা|টি|find|search|for|my|file|files|where is|where's|the|please|দাও|দিন|আছে|\\?|।)", " ").replaceAll("\\s+", " ").trim();
            if (term.length() >= 2) {
                r.files.addAll(db.files("name LIKE ? AND folder NOT LIKE '/.trash%'", new String[]{"%" + term + "%"}, "date DESC"));
                if (r.files.size() > 12) r.files.subList(12, r.files.size()).clear();
                r.text = r.files.isEmpty() ? (en ? "Nothing in your cloud matches \"" + term + "\". Try part of the name." : "ক্লাউডে \"" + term + "\" নামে কিছু পাইনি। নামের একটা অংশ লিখে দেখুন।")
                        : (en ? "Found " + r.files.size() + " in your cloud. Tap one to open it." : "ক্লাউডে " + UI.bn(r.files.size()) + "টি পেয়েছি। খুলতে ট্যাপ করুন।");
                r.actions.add(new String[]{en ? "Search in Cloud" : "ক্লাউডে খুঁজুন", "search:" + term});
                return r;
            }
        }
        if (has(q, "কত", "how many", "how much", "স্টোরেজ", "storage", "space left", "জায়গা আছে", "পরিসংখ্যান", "stats")) {
            long free = 0, tot = 0;
            try { StatFs s = new StatFs(Environment.getExternalStorageDirectory().getAbsolutePath()); free = s.getAvailableBytes(); tot = s.getTotalBytes(); } catch (Exception ignored) {}
            int photos = db.files("mime LIKE 'image%' AND folder NOT LIKE '/.trash%'", null, null).size();
            int vids = db.files("mime LIKE 'video%' AND folder NOT LIKE '/.trash%'", null, null).size();
            r.text = en ? "Your cloud holds " + cs[0] + " files (" + UI.size(cs[1]) + "): " + photos + " photos and " + vids + " videos. Telegram gives you unlimited space. Your phone has " + UI.size(free) + " free of " + UI.size(tot) + "."
                    : "আপনার ক্লাউডে " + UI.bn(cs[0]) + "টি ফাইল আছে (" + UI.size(cs[1]) + "), এর মধ্যে " + UI.bn(photos) + "টি ছবি আর " + UI.bn(vids) + "টি ভিডিও। Telegram-এ জায়গার কোনো সীমা নেই। ফোনে খালি আছে " + UI.size(free) + " (মোট " + UI.size(tot) + ")।";
            r.actions.add(new String[]{en ? "Storage analyzer" : "স্টোরেজ বিশ্লেষণ", "analyzer"});
            return r;
        }
        if (has(q, "ডুপ্লিকেট", "একই ফাইল", "duplicate", "same file")) {
            r.text = en ? "I'll scan your phone for identical files. The oldest copy is kept, the extra copies are pre-selected for deletion." : "ফোনে একই ফাইলের বাড়তি কপি খুঁজে দিচ্ছি। সবচেয়ে পুরনোটা রেখে বাকিগুলো মোছার জন্য নির্বাচিত থাকবে।";
            r.actions.add(new String[]{en ? "Find duplicates" : "ডুপ্লিকেট খুঁজুন", "duplicates"}); return r;
        }
        if (has(q, "বড় ফাইল", "বড়", "large", "big file", "biggest")) {
            r.text = en ? "These are files over 50 MB, biggest first. Upload them to the cloud, then delete them from the phone." : "৫০ MB-এর বেশি ফাইলগুলো বড় থেকে ছোট ক্রমে দেখাব। চাইলে ক্লাউডে তুলে ফোন থেকে মুছে দিন।";
            r.actions.add(new String[]{en ? "Show large files" : "বড় ফাইল দেখুন", "big"}); return r;
        }
        if (has(q, "খালি কর", "জায়গা খালি", "free up", "free space", "পরিষ্কার", "clean", "ক্যাশ", "cache", "ফোন ভরে", "full")) {
            r.text = en ? "Three quick wins: remove photos that are already backed up, clear duplicates, and clear the cache. Your cloud copies stay safe."
                    : "তিনভাবে দ্রুত জায়গা খালি হয়: ব্যাকআপ হওয়া ছবি ফোন থেকে সরান, ডুপ্লিকেট মুছুন, আর ক্যাশ পরিষ্কার করুন। ক্লাউডের কপি নিরাপদ থাকবে।";
            r.actions.add(new String[]{en ? "Free up space" : "জায়গা খালি করুন", "freeup"});
            r.actions.add(new String[]{en ? "Duplicates" : "ডুপ্লিকেট", "duplicates"});
            r.actions.add(new String[]{en ? "Clear cache" : "ক্যাশ পরিষ্কার", "cache"}); return r;
        }
        if (has(q, "ব্যাকআপ", "backup", "back up")) {
            Prefs p = new Prefs(a);
            if (has(q, "এখন", "শুরু", "চালাও", "করো", "now", "start", "run")) {
                r.text = en ? "Starting backup now. New files from your chosen folders will upload; anything already saved is skipped." : "এখনই ব্যাকআপ শুরু করছি। বাছাই করা ফোল্ডারের নতুন ফাইল যাবে, আগে রাখা ফাইল আবার যাবে না।";
                r.actions.add(new String[]{en ? "Back up now" : "এখনই ব্যাকআপ", "backup_now"}); return r;
            }
            r.text = (en ? "Auto backup is " + (p.autoBackup() ? "on for " + p.backupDirs().size() + " folders" : "off") + ". Pick folders like Camera or WhatsApp; you can limit it to Wi-Fi or charging. Files go to the cloud's Backup folder."
                    : "অটো ব্যাকআপ এখন " + (p.autoBackup() ? "চালু, " + UI.bn(p.backupDirs().size()) + "টি ফোল্ডারে" : "বন্ধ") + "। ক্যামেরা, WhatsApp-এর মতো ফোল্ডার বেছে নিন; চাইলে শুধু Wi-Fi বা চার্জে চলবে। ফাইল ক্লাউডের \"ব্যাকআপ\" ফোল্ডারে যায়।");
            r.actions.add(new String[]{en ? "Backup settings" : "ব্যাকআপ সেটিংস", "backup"});
            r.actions.add(new String[]{en ? "Back up now" : "এখনই ব্যাকআপ", "backup_now"}); return r;
        }
        if (has(q, "লক", "এনক্রিপ্ট", "পাসওয়ার্ড", "ভল্ট", "গোপন", "পিন", "vault", "encrypt", "password", "lock", "pin", "private")) {
            r.text = en ? "Private Vault encrypts files with AES-256 on your phone before upload, so only your password opens them. You can also lock the app with a PIN."
                    : "প্রাইভেট ভল্ট ফাইল আপলোডের আগেই ফোনে AES-256 দিয়ে লক করে, তাই শুধু আপনার পাসওয়ার্ডেই খোলে। চাইলে পুরো অ্যাপ পিন দিয়ে লক রাখতে পারেন।";
            r.actions.add(new String[]{en ? "Open vault" : "ভল্ট খুলুন", "vault"}); return r;
        }
        if (has(q, "মুছে", "ফিরিয়ে", "রিসাইকেল", "restore", "deleted", "trash", "bin", "undo")) {
            r.text = en ? "Deleted cloud files wait in the Recycle bin until you empty it. Open it to restore them." : "ক্লাউড থেকে মোছা ফাইল রিসাইকেল বিনে থাকে, যতক্ষণ না আপনি খালি করেন। সেখান থেকে ফিরিয়ে আনতে পারবেন।";
            r.actions.add(new String[]{en ? "Recycle bin" : "রিসাইকেল বিন", "bin"}); return r;
        }
        if (has(q, "নতুন ফোন", "সিঙ্ক", "অন্য ফোন", "new phone", "sync", "another phone", "reinstall")) {
            r.text = en ? "Everything lives in your Telegram. On a new phone, log in with the same number and tap Sync; your folders and files come back."
                    : "সব কিছু আপনার Telegram-এ থাকে। নতুন ফোনে একই নম্বরে লগইন করে সিঙ্ক চাপলেই ফোল্ডার আর ফাইল ফিরে আসবে।";
            r.actions.add(new String[]{en ? "Sync now" : "এখনই সিঙ্ক", "sync"}); return r;
        }
        if (has(q, "২ জিবি", "2gb", "2 gb", "সীমা", "limit", "size limit", "বড় ভিডিও")) {
            r.text = en ? "Telegram takes files up to 2 GB. Meghghor splits bigger files automatically and joins them again on download, so there's no real limit."
                    : "Telegram-এ একটা ফাইল সর্বোচ্চ ২ GB। মেঘঘর এর চেয়ে বড় ফাইল নিজে থেকে ভাগ করে রাখে, নামানোর সময় জোড়া লাগায়। তাই কার্যত কোনো সীমা নেই।";
            return r;
        }
        if (has(q, "নিরাপদ", "safe", "privacy", "গোপনীয়তা", "সার্ভার", "server", "data")) {
            r.text = en ? "Your files go straight to a private channel in your own Telegram. There is no Meghghor server and no ads; turn on the vault for extra protection."
                    : "ফাইল সরাসরি আপনার নিজের Telegram-এর একটা প্রাইভেট চ্যানেলে যায়। মেঘঘরের কোনো সার্ভার বা বিজ্ঞাপন নেই। বাড়তি সুরক্ষা চাইলে ভল্ট চালু করুন।";
            r.actions.add(new String[]{en ? "Open vault" : "ভল্ট খুলুন", "vault"}); return r;
        }
        if (has(q, "থিম", "ডার্ক", "রং", "theme", "dark", "colour", "color", "ভাষা", "language", "english", "বাংলা")) {
            r.text = en ? "Settings has 10 themes (Light, Dark, AMOLED, Ocean, Rose and more) and the Bangla / English switch." : "সেটিংসে ১০টি থিম (লাইট, ডার্ক, AMOLED, সমুদ্র নীল, গোলাপি…) আর বাংলা / English বদলানোর অপশন আছে।";
            r.actions.add(new String[]{en ? "Open settings" : "সেটিংস খুলুন", "settings"}); return r;
        }
        if (has(q, "আপলোড", "upload", "রাখব", "রাখবো", "save to cloud")) {
            r.text = en ? "Tap Upload on Home, share a file from any app to Meghghor, or long-press a folder in the Phone tab and choose Upload to cloud."
                    : "হোমে \"আপলোড\" চাপুন, যেকোনো অ্যাপ থেকে মেঘঘরে শেয়ার করুন, অথবা ফোন ট্যাবে ফোল্ডারে লম্বা চাপ দিয়ে \"ক্লাউডে আপলোড\" বেছে নিন।";
            r.actions.add(new String[]{en ? "Upload files" : "ফাইল আপলোড", "upload"});
            r.actions.add(new String[]{en ? "Upload queue" : "আপলোড তালিকা", "queue"}); return r;
        }
        if (has(q, "নোট", "note")) {
            r.text = en ? "Notes are saved as text files in your cloud's Notes folder, so they follow you to any phone." : "নোটগুলো ক্লাউডের \"নোট\" ফোল্ডারে টেক্সট ফাইল হিসেবে থাকে, তাই যেকোনো ফোনে পাবেন।";
            r.actions.add(new String[]{en ? "Open notes" : "নোট খুলুন", "notes"}); return r;
        }
        if (has(q, "কী পারো", "কি পারো", "সাহায্য", "help", "what can you", "ফিচার", "feature")) {
            r.text = en ? "I can find files by name, tell you what's using space, start a backup, clean duplicates and cache, restore deleted files and explain any feature."
                    : "আমি নাম দিয়ে ফাইল খুঁজি, কী কত জায়গা নিচ্ছে বলি, ব্যাকআপ চালাই, ডুপ্লিকেট আর ক্যাশ পরিষ্কার করি, মোছা ফাইল ফিরিয়ে আনি আর যেকোনো ফিচার বুঝিয়ে দিই।";
            suggest(r); return r;
        }
        return null;
    }

    static void suggest(Reply r) {
        boolean en = L.en;
        r.actions.add(new String[]{en ? "Free up space" : "জায়গা খালি করুন", "freeup"});
        r.actions.add(new String[]{en ? "Back up now" : "এখনই ব্যাকআপ", "backup_now"});
        r.actions.add(new String[]{en ? "Storage analyzer" : "স্টোরেজ বিশ্লেষণ", "analyzer"});
    }

    // ------------------------------------------------------------------ Gemini (optional)
    static String manual(MainActivity a) {
        long[] cs = Db.get(a).cloudStats(); Prefs p = new Prefs(a);
        return "You are \"Megh AI\" (মেঘ AI), the built-in assistant of the Android app Meghghor (মেঘঘর), made by Md Sojib Hossain. " +
                "Meghghor stores the user's files in a private channel of their own Telegram account: unlimited, free, no Meghghor server, no ads, open source. " +
                "Tabs: Home, Cloud (folders, search, filters, star, rename, move, colour folders, recycle bin), Gallery (phone/cloud photo timeline with backup badges), " +
                "Phone (file manager with copy, move, zip, unzip, upload a whole folder), Tools (storage analyzer, large files, duplicates, free up space, empty folders, cache, upload queue, recycle bin). " +
                "Auto backup: chosen folders (Camera, Screenshots, WhatsApp, Download...), Wi-Fi only, charging only, every 1/6/24 h, never uploads the same file twice, files go to the Backup folder. " +
                "Files over 2 GB are split and re-joined automatically. Uploads are auto-sorted into Photos, Videos, Documents, Audio, Archives, Apps folders. " +
                "Private Vault: optional AES-256 encryption before upload with the user's password, plus app PIN lock. Notes are text files in the Notes folder. " +
                "A new phone gets everything back after login and Sync. Settings: 10 themes, Bangla/English, intro slides. " +
                "Live stats: cloud files " + cs[0] + ", cloud size " + UI.size(cs[1]) + ", auto backup " + (p.autoBackup() ? "on" : "off") + ", encryption " + (p.encrypt() ? "on" : "off") + ". " +
                "Answer in the user's language (Bangla or English), friendly and short (under 80 words), plain text with no markdown. " +
                "If an app action would help, add one last line exactly: ACTION: followed by comma-separated ids from " +
                "[backup_now, backup, big, duplicates, freeup, cache, bin, analyzer, vault, settings, sync, queue, upload, notes, search:<words>].";
    }

    static Reply gemini(MainActivity a, String q) throws Exception {
        Prefs p = new Prefs(a);
        String model = p.s("aiModel", "gemini-flash-latest");
        JSONObject body = new JSONObject();
        body.put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", manual(a)))));
        JSONArray contents = new JSONArray();
        int from = Math.max(0, history.size() - 10);
        for (int i = from; i < history.size(); i++) { String[] h = history.get(i);
            contents.put(new JSONObject().put("role", h[0]).put("parts", new JSONArray().put(new JSONObject().put("text", h[1])))); }
        contents.put(new JSONObject().put("role", "user").put("parts", new JSONArray().put(new JSONObject().put("text", q))));
        body.put("contents", contents);
        HttpURLConnection c = (HttpURLConnection) new URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent").openConnection();
        c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(15000); c.setReadTimeout(60000);
        c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("x-goog-api-key", p.s("aiKey", ""));
        try (OutputStream os = c.getOutputStream()) { os.write(body.toString().getBytes("UTF-8")); }
        int code = c.getResponseCode();
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"))) { String ln; while ((ln = br.readLine()) != null) sb.append(ln); }
        if (code >= 400) throw new IOException("Gemini " + code + ": " + new JSONObject(sb.toString()).optJSONObject("error").optString("message"));
        JSONArray parts = new JSONObject(sb.toString()).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");
        StringBuilder txt = new StringBuilder(); for (int i = 0; i < parts.length(); i++) txt.append(parts.getJSONObject(i).optString("text"));
        Reply r = new Reply();
        String t = txt.toString().trim();
        int ai = t.lastIndexOf("ACTION:");
        if (ai >= 0) {
            for (String id : t.substring(ai + 7).split(",")) { id = id.trim(); if (!id.isEmpty()) r.actions.add(new String[]{label(id), id}); }
            t = t.substring(0, ai).trim();
        }
        r.text = t.replace("**", "");
        return r;
    }

    static String label(String id) {
        boolean en = L.en;
        if (id.startsWith("search:")) return (en ? "Search: " : "খুঁজুন: ") + id.substring(7);
        switch (id) {
            case "backup_now": return en ? "Back up now" : "এখনই ব্যাকআপ"; case "backup": return en ? "Backup settings" : "ব্যাকআপ সেটিংস";
            case "big": return en ? "Large files" : "বড় ফাইল"; case "duplicates": return en ? "Duplicates" : "ডুপ্লিকেট";
            case "freeup": return en ? "Free up space" : "জায়গা খালি করুন"; case "cache": return en ? "Clear cache" : "ক্যাশ পরিষ্কার";
            case "bin": return en ? "Recycle bin" : "রিসাইকেল বিন"; case "analyzer": return en ? "Storage analyzer" : "স্টোরেজ বিশ্লেষণ";
            case "vault": return en ? "Private vault" : "প্রাইভেট ভল্ট"; case "settings": return en ? "Settings" : "সেটিংস";
            case "sync": return en ? "Sync now" : "এখনই সিঙ্ক"; case "queue": return en ? "Upload queue" : "আপলোড তালিকা";
            case "upload": return en ? "Upload files" : "ফাইল আপলোড"; case "notes": return en ? "Notes" : "নোট";
        }
        return id;
    }

    static void run(MainActivity a, String id) {
        if (id.startsWith("search:")) { a.closeAllOverlays(); a.select(1); ((CloudTab) a.tabs[1]).searchFor(id.substring(7)); return; }
        switch (id) {
            case "backup_now": Tools.backupNow(a); break; case "backup": Settings.backup(a); break;
            case "big": Tools.bigFiles(a); break; case "duplicates": Tools.duplicates(a); break;
            case "freeup": Tools.freeUp(a); break; case "cache": Tools.clearCache(a); break;
            case "bin": Tools.recycleBin(a); break; case "analyzer": Tools.analyze(a); break;
            case "vault": Settings.vault(a); break; case "settings": Settings.open(a); break;
            case "sync": Tools.syncNow(a); break; case "queue": Tools.queue(a); break;
            case "upload": a.closeAllOverlays(); a.pickFolder = "/"; a.pickFiles(null); break;
            case "notes": Notes.open(a); break;
        }
    }

    // ------------------------------------------------------------------ chat screen
    public static void open(MainActivity a) {
        LinearLayout box = UI.col(a);
        ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false);
        LinearLayout list = UI.col(a); int pd = UI.dp(a, 16); list.setPadding(pd, 0, pd, UI.dp(a, 12));
        sv.addView(list);
        box.addView(sv, UI.lp(UI.MP, 0, 1));

        // intro card
        LinearLayout intro = UI.col(a); intro.setGravity(Gravity.CENTER_HORIZONTAL); intro.setPadding(0, UI.dp(a, 8), 0, UI.dp(a, 14));
        Orb orb = new Orb(a); intro.addView(orb, UI.lp(UI.dp(a, 76), UI.dp(a, 76)));
        TextView h = UI.title(a, L.en ? "Hi, I'm Megh AI" : "আমি মেঘ AI", 22); h.setGravity(Gravity.CENTER); intro.addView(h, UI.lpm(a, UI.MP, UI.WC, 0, 12, 0, 2));
        TextView s = UI.text(a, L.en ? "Made for Meghghor. Ask me to find a file, free up space or explain a feature." : "শুধু মেঘঘরের জন্য তৈরি। ফাইল খুঁজতে, জায়গা খালি করতে বা কোনো ফিচার বুঝতে জিজ্ঞেস করুন।", 13.5f, Th.sub, null);
        s.setGravity(Gravity.CENTER); intro.addView(s);
        String key = new Prefs(a).s("aiKey", "");
        TextView mode = UI.text(a, key.isEmpty() ? (L.en ? "● Offline mode · add a free Gemini key in Settings for open questions" : "● অফলাইন মোড · যেকোনো প্রশ্নের জন্য সেটিংসে ফ্রি Gemini কী দিন")
                : (L.en ? "● Smart mode on (Gemini)" : "● স্মার্ট মোড চালু (Gemini)"), 12, key.isEmpty() ? Th.sub : Th.ok, Th.bold);
        mode.setGravity(Gravity.CENTER); intro.addView(mode, UI.lpm(a, UI.MP, UI.WC, 0, 8, 0, 0));
        list.addView(intro);

        String[] sugg = L.en ? new String[]{"How much space do I have?", "Free up my phone", "Find my PDF", "Back up now", "Is my data safe?", "Restore a deleted file"}
                : new String[]{"আমার কত জায়গা আছে?", "ফোনে জায়গা খালি করো", "আমার PDF খুঁজে দাও", "এখনই ব্যাকআপ করো", "আমার ফাইল কি নিরাপদ?", "মোছা ফাইল ফিরিয়ে আনো"};
        HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = UI.row(a); chips.setPadding(UI.dp(a, 16), 0, UI.dp(a, 16), 0); hs.addView(chips);

        LinearLayout bar = UI.row(a); bar.setPadding(UI.dp(a, 12), UI.dp(a, 8), UI.dp(a, 12), UI.dp(a, 14));
        EditText in = UI.input(a, L.en ? "Ask Megh AI…" : "মেঘ AI-কে জিজ্ঞেস করুন…", android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        in.setBackground(UI.round(Th.surface, UI.dp(a, 26))); in.setPadding(UI.dp(a, 20), 0, UI.dp(a, 12), 0); in.setImeOptions(EditorInfo.IME_ACTION_SEND);
        bar.addView(in, UI.lp(0, UI.dp(a, 52), 1));
        View send = UI.darkBtn(a, "next", L.en ? "Send" : "পাঠান");
        bar.addView(send, UI.lpm(a, UI.dp(a, 52), UI.dp(a, 52), 10, 0, 0, 0));
        ((UI.IconView) send).pref(UI.dp(a, 52));

        final Runnable[] ask = new Runnable[1];
        UI.StrCb askText = text -> {
            if (text.trim().isEmpty()) return;
            in.setText("");
            list.addView(bubble(a, text, true));
            TextView typing = UI.text(a, "…", 22, Th.sub, Th.bold); list.addView(typing, UI.lpm(a, UI.WC, UI.WC, 6, 4, 0, 4));
            sv.post(() -> sv.fullScroll(View.FOCUS_DOWN));
            new Thread(() -> {
                Reply r = offline(a, text);
                String k = new Prefs(a).s("aiKey", "");
                if ((r == null || text.length() > 60) && !k.isEmpty()) {
                    try { Reply g = gemini(a, text); if (g.text != null && !g.text.isEmpty()) { if (r != null && g.files.isEmpty()) g.files.addAll(r.files); r = g; } }
                    catch (Exception e) { if (r == null) { r = new Reply(); r.text = (L.en ? "Couldn't reach Gemini: " : "Gemini-তে যাওয়া গেল না: ") + e.getMessage(); } }
                }
                if (r == null) {
                    r = new Reply();
                    List<Db.F> fs = Db.get(a).files("name LIKE ? AND folder NOT LIKE '/.trash%'", new String[]{"%" + text.trim() + "%"}, "date DESC");
                    if (!fs.isEmpty()) { r.files.addAll(fs.subList(0, Math.min(8, fs.size()))); r.text = L.en ? "These files in your cloud match:" : "ক্লাউডে এই ফাইলগুলো মিলেছে:"; }
                    else { r.text = L.en ? "I'm not sure about that one yet. I can help with files, backup, space, the vault and settings. Add a free Gemini key in Settings and I can answer anything."
                            : "এটা এখনো ঠিক বুঝিনি। ফাইল, ব্যাকআপ, জায়গা, ভল্ট আর সেটিংস নিয়ে সাহায্য করতে পারি। সেটিংসে ফ্রি Gemini কী দিলে যেকোনো প্রশ্নের উত্তর দেব।"; suggest(r); }
                }
                history.add(new String[]{"user", text}); history.add(new String[]{"model", r.text});
                final Reply fr = r;
                a.runOnUiThread(() -> { list.removeView(typing); list.addView(answer(a, fr)); sv.post(() -> sv.fullScroll(View.FOCUS_DOWN)); });
            }).start();
        };
        for (String sg : sugg) { TextView c = UI.chip(a, sg, false); c.setOnClickListener(v -> askText.on(sg)); chips.addView(c, UI.lpm(a, UI.WC, UI.WC, 0, 0, 8, 0)); }
        box.addView(hs, UI.lpm(a, UI.MP, UI.WC, 0, 4, 0, 0));
        box.addView(bar);
        send.setOnClickListener(v -> askText.on(in.getText().toString()));
        in.setOnEditorActionListener((v, id, e) -> { askText.on(in.getText().toString()); return true; });
        a.overlay(L.en ? "Megh AI" : "মেঘ AI", box);
    }

    static View bubble(MainActivity a, String text, boolean me) {
        LinearLayout w = UI.row(a); w.setGravity(me ? Gravity.END : Gravity.START);
        TextView t = UI.text(a, text, 15, me ? Th.onAccent : Th.ink, null);
        t.setPadding(UI.dp(a, 16), UI.dp(a, 10), UI.dp(a, 16), UI.dp(a, 10));
        t.setBackground(UI.round(me ? Th.a1 : Th.surface, UI.dp(a, 22)));
        t.setMaxWidth((int) (a.getResources().getDisplayMetrics().widthPixels * 0.78f));
        t.setTextIsSelectable(!me);
        w.addView(t);
        w.setPadding(0, UI.dp(a, 5), 0, UI.dp(a, 5));
        return w;
    }

    static View answer(MainActivity a, Reply r) {
        LinearLayout c = UI.col(a);
        c.addView(bubble(a, r.text, false));
        if (!r.files.isEmpty()) {
            LinearLayout g = UI.group(a);
            for (Db.F f : r.files) {
                LinearLayout row = UI.navRow(a, f.icon(), Icons.colorFor(f.icon()), f.name, UI.size(f.size) + " · " + L.folder(f.folder.substring(f.folder.lastIndexOf('/') + 1).isEmpty() ? "/" : f.folder.substring(f.folder.lastIndexOf('/') + 1)), v -> a.fetchThen(f, a::openLocal));
                UI.addRow(g, row);
            }
            c.addView(g, UI.lpm(a, UI.MP, UI.WC, 0, 4, UI.dp(a, 12) / 3, 4));
        }
        if (!r.actions.isEmpty()) {
            HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false);
            LinearLayout rr = UI.row(a); hs.addView(rr);
            for (String[] ac : r.actions) { LinearLayout b = UI.btn(a, "next", ac[0], rr.getChildCount() == 0 ? 0 : 1); b.setOnClickListener(v -> run(a, ac[1])); rr.addView(b, UI.lpm(a, UI.WC, UI.WC, 0, 0, 8, 0)); }
            c.addView(hs, UI.lpm(a, UI.MP, UI.WC, 0, 4, 0, 6));
        }
        return c;
    }

    /** Animated gradient orb used as the AI's face. */
    public static class Orb extends View {
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG); float t;
        public Orb(android.content.Context c) { super(c); }
        @Override protected void onDraw(android.graphics.Canvas c) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f; t += 0.02f;
            float dx = (float) Math.cos(t) * r * 0.5f, dy = (float) Math.sin(t * 1.3f) * r * 0.5f;
            p.setShader(new android.graphics.RadialGradient(w / 2 + dx, h / 2 + dy, r * 1.4f, new int[]{0xFF7DD3FC, 0xFF6366F1, 0xFF111318}, new float[]{0f, 0.5f, 1f}, android.graphics.Shader.TileMode.CLAMP));
            c.drawCircle(w / 2, h / 2, r, p); p.setShader(null);
            Icons.draw(c, "cloud", w / 2, h / 2, r * 0.9f, 0xFFFFFFFF);
            postInvalidateDelayed(50);
        }
    }
}
