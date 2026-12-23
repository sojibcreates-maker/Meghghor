package com.sojib.meghghor;

import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Set;

/** Settings, the private vault and auto-backup screens (overlays). */
public class Settings {
    static LinearLayout page(MainActivity a) { LinearLayout l = UI.col(a); int p = UI.dp(a, 18); l.setPadding(p, 0, p, UI.dp(a, 30)); return l; }
    static TextView head(MainActivity a, String s) { TextView t = UI.text(a, s, 16, Th.sub, Th.bold); t.setPadding(UI.dp(a, 6), UI.dp(a, 18), 0, UI.dp(a, 10)); return t; }

    public static void open(MainActivity a) {
        LinearLayout l = page(a); Prefs p = new Prefs(a); Tg tg = Tg.get(a);

        // account
        LinearLayout acc = UI.row(a); acc.setBackground(UI.round(Th.hero(), UI.dp(a, 28)));
        acc.setPadding(UI.dp(a, 16), UI.dp(a, 16), UI.dp(a, 16), UI.dp(a, 16));
        String fn = tg.me == null ? "Telegram" : (tg.me.firstName + " " + tg.me.lastName).trim();
        TextView av = UI.text(a, fn.isEmpty() ? "M" : fn.substring(0, 1).toUpperCase(), 20, 0xFF111318, Th.bold); av.setGravity(Gravity.CENTER);
        av.setBackground(UI.round(0xFFFFFFFF, UI.dp(a, 26)));
        acc.addView(av, UI.lp(UI.dp(a, 52), UI.dp(a, 52)));
        LinearLayout at = UI.col(a);
        at.addView(UI.text(a, fn, 17, 0xFFFFFFFF, Th.bold));
        at.addView(UI.text(a, tg.me == null ? "" : "+" + tg.me.phoneNumber + L.t(" · Telegram-এ যুক্ত"), 13, 0xB3FFFFFF, null));
        acc.addView(at, UI.lpm(a, 0, UI.WC, 14, 0, 0, 0)); ((LinearLayout.LayoutParams) at.getLayoutParams()).weight = 1;
        l.addView(acc);

        l.addView(head(a, L.t("ভাষা ও চেহারা")));
        LinearLayout g0 = UI.group(a);
        LinearLayout lr = UI.row(a); lr.setPadding(UI.dp(a, 8), UI.dp(a, 10), UI.dp(a, 8), UI.dp(a, 10));
        View lb = UI.badge(a, "lang", Th.ink, 44); lr.addView(lb);
        TextView lt = UI.text(a, L.t("ভাষা"), 15.5f, Th.ink, Th.bold); lr.addView(lt, UI.lpm(a, 0, UI.WC, 12, 0, 8, 0)); ((LinearLayout.LayoutParams) lt.getLayoutParams()).weight = 1;
        lr.addView(UI.segmented(a, new String[]{"বাংলা", "English"}, L.en ? 1 : 0, i -> {
            String want = i == 1 ? "en" : "bn"; if (want.equals(p.s("lang", "bn"))) return;
            p.put("lang", want); UI.toast(a, i == 1 ? "Switching to English…" : "বাংলায় বদলানো হচ্ছে…"); a.root.postDelayed(a::restartApp, 400); }));
        UI.addRow(g0, lr);
        LinearLayout tr = UI.col(a); tr.setPadding(UI.dp(a, 8), UI.dp(a, 12), UI.dp(a, 8), UI.dp(a, 14));
        tr.addView(UI.text(a, L.t("থিম"), 15.5f, Th.ink, Th.bold), UI.lpm(a, UI.WC, UI.WC, 0, 0, 0, 12));
        GridLayout tg2 = new GridLayout(a); tg2.setColumnCount(5);
        int cell = (a.getResources().getDisplayMetrics().widthPixels - UI.dp(a, 36 + 16 + 16)) / 5;
        for (int i = 0; i < Th.NAMES.length; i++) {
            final int idx = i;
            LinearLayout c = UI.col(a); c.setGravity(Gravity.CENTER_HORIZONTAL);
            FrameLayout sw = new FrameLayout(a);
            View dot = new View(a);
            if (i == 0) { android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFFFFFFFF, 0xFF15171C}); gd.setShape(android.graphics.drawable.GradientDrawable.OVAL); dot.setBackground(gd); }
            else { android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(); gd.setShape(android.graphics.drawable.GradientDrawable.OVAL); gd.setColor(Th.PREVIEW[i]); if (Th.PREVIEW[i] == 0xFF15171C) { gd.setColors(new int[]{0xFFF5F6F8, 0xFFF5F6F8}); gd.setStroke(UI.dp(a, 1), 0xFFDDE0E5); } dot.setBackground(gd); }
            sw.addView(dot, new FrameLayout.LayoutParams(UI.dp(a, 40), UI.dp(a, 40), Gravity.CENTER));
            if (p.theme() == i) { View ring = new View(a); android.graphics.drawable.GradientDrawable rg = new android.graphics.drawable.GradientDrawable(); rg.setShape(android.graphics.drawable.GradientDrawable.OVAL); rg.setStroke(UI.dp(a, 2.5f), Th.a1); ring.setBackground(rg);
                sw.addView(ring, new FrameLayout.LayoutParams(UI.dp(a, 50), UI.dp(a, 50), Gravity.CENTER)); }
            c.addView(sw, UI.lp(UI.dp(a, 52), UI.dp(a, 52)));
            TextView n = UI.text(a, L.t(Th.NAMES[i]), 11, p.theme() == i ? Th.ink : Th.sub, Th.bold); n.setGravity(Gravity.CENTER); n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.END);
            c.addView(n, UI.lp(cell, UI.WC));
            c.setOnClickListener(v -> { p.put("theme", idx); Th.load(a); a.rebuildAll(); });
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams(); gp.width = cell; gp.bottomMargin = UI.dp(a, 10);
            tg2.addView(c, gp);
        }
        tr.addView(tg2);
        UI.addRow(g0, tr);
        UI.addRow(g0, UI.switchRow(a, "grid", L.t("ফাইল গ্রিডে দেখান"), L.t("বন্ধ করলে তালিকা আকারে"), p.grid(), on -> { p.put("grid", on); a.refreshAll(); }));
        UI.addRow(g0, UI.switchRow(a, "slides", L.t("প্রতিবার খোলার সময় স্লাইড শো"), L.t("বন্ধ থাকলে শুধু প্রথমবার দেখাবে"), p.b("introAlways", false), on -> p.put("introAlways", on)));
        UI.addRow(g0, UI.navRow(a, "slides", Th.ink, L.t("স্লাইড শো আবার দেখুন"), L.t("অ্যাপের মূল ফিচারগুলো এক নজরে"), v -> { a.closeAllOverlays(); Intro.show(a, a::rebuildAll); }));
        l.addView(g0);

        l.addView(head(a, L.t("মেঘ AI")));
        LinearLayout ga = UI.group(a);
        String key = p.s("aiKey", "");
        UI.addRow(ga, UI.navRow(a, "ai", Th.ink, L.t("মেঘ AI খুলুন"), L.t("ফাইল খোঁজা, জায়গা খালি, যেকোনো প্রশ্ন"), v -> Ai.open(a)));
        UI.addRow(ga, UI.navRow(a, "key", Th.ink, L.t("Gemini API কী (ঐচ্ছিক)"), key.isEmpty() ? L.t("দিলে AI যেকোনো প্রশ্নের উত্তর দেবে · ফ্রি") : L.t("সেট আছে ✓ · স্মার্ট মোড চালু"), v ->
                UI.prompt(a, L.t("Gemini API কী"), "AIza…", key, true, s2 -> { p.put("aiKey", s2.trim()); UI.toast(a, s2.trim().isEmpty() ? L.t("কী সরানো হয়েছে") : L.t("স্মার্ট মোড চালু হয়েছে")); a.closeOverlay(); open(a); })));
        UI.addRow(ga, UI.navRow(a, "next", Th.ink, L.t("ফ্রি কী নিন"), "aistudio.google.com/apikey", v -> a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://aistudio.google.com/apikey")))));
        l.addView(ga);

        l.addView(head(a, L.t("গুছিয়ে রাখা")));
        LinearLayout g1 = UI.group(a);
        UI.addRow(g1, UI.switchRow(a, "folder", L.t("স্বয়ংক্রিয় সাজানো"), L.t("আপলোড করা ফাইল ধরন অনুযায়ী ছবি, ভিডিও, ডকুমেন্ট… ফোল্ডারে যাবে"), p.autoSort(), on -> p.put("autoSort", on)));
        UI.addRow(g1, UI.navRow(a, "shield", Th.ink, L.t("অটো ব্যাকআপ"), p.autoBackup() ? L.t("চালু") : L.t("বন্ধ"), v -> backup(a)));
        UI.addRow(g1, UI.navRow(a, "lock", Th.ink, L.t("প্রাইভেট ভল্ট"), L.t("এনক্রিপশন ও অ্যাপ পিন"), v -> vault(a)));
        l.addView(g1);

        l.addView(head(a, L.t("স্টোরেজ")));
        LinearLayout g2 = UI.group(a);
        UI.addRow(g2, UI.navRow(a, "phone", Th.ink, L.t("সব ফাইলের অনুমতি"), a.hasAllFiles() ? L.t("চালু আছে ✓") : L.t("বন্ধ · ফাইল ম্যানেজার ও WhatsApp ব্যাকআপের জন্য দরকার"), v -> a.askAllFiles()));
        UI.addRow(g2, UI.navRow(a, "sync", Th.ink, L.t("ক্লাউড সিঙ্ক"), L.t("শেষ: ") + UI.ago(p.l("lastSync", 0)), v -> Tools.syncNow(a)));
        UI.addRow(g2, UI.navRow(a, "trash", Th.ink, L.t("ক্যাশ পরিষ্কার"), L.t("অস্থায়ী ফাইল মুছুন"), v -> Tools.clearCache(a)));
        if (Config.API_ID == 0) UI.addRow(g2, UI.navRow(a, "key", Th.ink, L.t("Telegram API কী"), "API ID: " + p.apiId(), v -> UI.toast(a, L.t("কী বদলাতে লগআউট করে আবার সেটআপ করুন"))));
        l.addView(g2);

        l.addView(head(a, L.t("সম্পর্কে")));
        LinearLayout g3 = UI.group(a);
        UI.addRow(g3, UI.navRow(a, "refresh", Th.ink, L.t("মেঘঘর ২.৩"), L.t("আপডেট দেখুন · ওপেন সোর্স · বিজ্ঞাপন নেই"), v -> Updater.check(a, true)));
        UI.addRow(g3, UI.switchRow(a, "refresh", L.t("অটো আপডেট চেক"), L.t("দিনে একবার নতুন সংস্করণ খুঁজবে"), p.b("autoUpdate", true), on -> p.put("autoUpdate", on)));
        UI.addRow(g3, UI.navRow(a, "info", Th.ink, L.t("ডেভেলপার"), "Md Sojib Hossain", v -> developer(a)));
        UI.addRow(g3, UI.navRow(a, "shield", Th.ink, L.t("গোপনীয়তা"), L.t("ফাইল সরাসরি আপনার Telegram-এ যায়, কোনো সার্ভারে নয়"), v -> {}));
        UI.addRow(g3, UI.navRow(a, "logout", Th.err, L.t("লগআউট"), L.t("এই ফোন থেকে Telegram সংযোগ বন্ধ"), v -> UI.confirm(a, L.t("লগআউট করবেন?"), L.t("ক্লাউডের ফাইল Telegram-এ থেকে যাবে। আবার লগইন করলেই ফিরে আসবে।"), L.t("লগআউট"), true, () -> {
            Db.get(a).clearFiles(); Db.get(a).getWritableDatabase().delete("queue", null, null); p.put("lastSync", 0L); tg.logout(); a.closeOverlay();
        })));
        l.addView(g3);
        TextView cr = UI.text(a, "Developed by Md Sojib Hossain", 12.5f, Th.sub, null); cr.setGravity(Gravity.CENTER);
        l.addView(cr, UI.lpm(a, UI.MP, UI.WC, 0, 22, 0, 0));
        a.overlay(L.t("সেটিংস"), Tools.scroll(a, l));
    }

    /** About the developer + project links. */
    public static void developer(MainActivity a) {
        LinearLayout l = page(a);
        LinearLayout hero = UI.col(a); hero.setBackground(UI.round(Th.hero(), UI.dp(a, 28)));
        int pd = UI.dp(a, 22); hero.setPadding(pd, pd, pd, pd); hero.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView av = UI.text(a, "SH", 30, 0xFF111318, Th.bold); av.setGravity(Gravity.CENTER);
        av.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFFFFFFFF, 0xFFC9CDD6}));
        ((android.graphics.drawable.GradientDrawable) av.getBackground()).setShape(android.graphics.drawable.GradientDrawable.OVAL);
        hero.addView(av, UI.lp(UI.dp(a, 92), UI.dp(a, 92)));
        TextView nm = UI.text(a, "Md Sojib Hossain", 23, 0xFFFFFFFF, Th.bold); nm.setGravity(Gravity.CENTER);
        hero.addView(nm, UI.lpm(a, UI.MP, UI.WC, 0, 14, 0, 0));
        TextView rl = UI.text(a, L.t("মোঃ সজীব হোসেন · অ্যাপ ডেভেলপার"), 13.5f, 0xB3FFFFFF, null); rl.setGravity(Gravity.CENTER); hero.addView(rl);
        TextView bio = UI.text(a, L.t("বাংলাদেশি, প্রবাসে কাজের পাশাপাশি বাংলা ভাষাভাষীদের জন্য সহজ, বিজ্ঞাপনমুক্ত, ওপেন সোর্স অ্যাপ বানাই। মেঘঘর তার একটি।"), 14, 0xD9FFFFFF, null);
        bio.setGravity(Gravity.CENTER); hero.addView(bio, UI.lpm(a, UI.MP, UI.WC, 0, 12, 0, 0));
        l.addView(hero, UI.lpm(a, UI.MP, UI.WC, 0, 4, 0, 6));

        l.addView(head(a, L.t("প্রজেক্ট")));
        LinearLayout g = UI.group(a);
        String gh = "https://github.com/" + Updater.OWNER, repo = gh + "/" + Updater.REPO;
        UI.addRow(g, UI.navRow(a, "share", Th.ink, L.t("GitHub প্রোফাইল"), "github.com/" + Updater.OWNER, v -> web(a, gh)));
        UI.addRow(g, UI.navRow(a, "doc", Th.ink, L.t("সোর্স কোড"), Updater.OWNER + "/" + Updater.REPO, v -> web(a, repo)));
        UI.addRow(g, UI.navRow(a, "download", Th.ink, L.t("সব রিলিজ"), L.t("APK ও Linux .deb ডাউনলোড"), v -> web(a, Updater.PAGE)));
        UI.addRow(g, UI.navRow(a, "info", Th.ink, L.t("সমস্যা জানান"), L.t("GitHub Issues-এ লিখুন"), v -> web(a, repo + "/issues/new")));
        l.addView(g);

        l.addView(head(a, L.t("আপডেট")));
        LinearLayout g2 = UI.group(a);
        UI.addRow(g2, UI.navRow(a, "refresh", Th.ink, L.t("আপডেট দেখুন"), L.t("আপনার সংস্করণ ") + Updater.current(a), v -> Updater.check(a, true)));
        l.addView(g2);
        TextView cr = UI.text(a, L.t("ভালোবাসা দিয়ে বানানো, বাংলাদেশ থেকে ♥"), 12.5f, Th.sub, null); cr.setGravity(Gravity.CENTER);
        l.addView(cr, UI.lpm(a, UI.MP, UI.WC, 0, 22, 0, 0));
        a.overlay(L.t("ডেভেলপার"), Tools.scroll(a, l));
    }

    static void web(MainActivity a, String url) {
        try { a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))); } catch (Exception e) { UI.toast(a, url); }
    }

    public static void vault(MainActivity a) {
        LinearLayout l = page(a); Prefs p = new Prefs(a);
        LinearLayout hero = UI.row(a); hero.setBackground(UI.round(Th.hero(), UI.dp(a, 28)));
        hero.setPadding(UI.dp(a, 18), UI.dp(a, 18), UI.dp(a, 18), UI.dp(a, 18));
        UI.IconView ic = new UI.IconView(a, "lock", 0xFF111318); ic.scale(0.45f); ic.setBackground(UI.round(0xFFFFFFFF, UI.dp(a, 18)));
        hero.addView(ic, UI.lp(UI.dp(a, 52), UI.dp(a, 52)));
        LinearLayout ht = UI.col(a);
        ht.addView(UI.text(a, L.t("প্রাইভেট ভল্ট"), 18, 0xFFFFFFFF, Th.bold));
        ht.addView(UI.text(a, L.t("ফাইল ফোনেই AES-256 দিয়ে লক হয়ে তারপর Telegram-এ যায়। পাসওয়ার্ড ছাড়া কেউ খুলতে পারবে না, Telegram-ও না।"), 12.5f, 0xB3FFFFFF, null));
        hero.addView(ht, UI.lpm(a, 0, UI.WC, 14, 0, 0, 0)); ((LinearLayout.LayoutParams) ht.getLayoutParams()).weight = 1;
        l.addView(hero);

        l.addView(head(a, L.t("এনক্রিপশন")));
        LinearLayout g = UI.group(a);
        UI.addRow(g, UI.switchRow(a, "lock", L.t("নতুন আপলোড এনক্রিপ্ট করুন"), p.encPass().isEmpty() ? L.t("আগে একটি পাসওয়ার্ড দিন") : L.t("পাসওয়ার্ড সেট আছে"), p.encrypt(), on -> {
            if (on && p.encPass().isEmpty()) { setPass(a, () -> { p.put("enc", true); a.closeOverlay(); vault(a); }); return; }
            p.put("enc", on); a.refreshAll(); }));
        UI.addRow(g, UI.navRow(a, "key", Th.ink, p.encPass().isEmpty() ? L.t("পাসওয়ার্ড দিন") : L.t("পাসওয়ার্ড বদলান"), L.t("অন্য ফোনে লক করা ফাইল খুলতেও এটি লাগবে"), v -> setPass(a, () -> { a.closeOverlay(); vault(a); })));
        l.addView(g);
        l.addView(UI.text(a, L.t("সতর্কতা: পাসওয়ার্ড ভুলে গেলে লক করা ফাইল আর খোলা যাবে না। কোথাও লিখে রাখুন। পাসওয়ার্ড বদলালে আগের ফাইল খুলতে আগের পাসওয়ার্ড লাগবে।"), 12.5f, Th.err, null), UI.lpm(a, UI.MP, UI.WC, 6, 10, 6, 0));

        l.addView(head(a, L.t("অ্যাপ লক")));
        LinearLayout g2 = UI.group(a);
        UI.addRow(g2, UI.switchRow(a, "lock", L.t("পিন দিয়ে অ্যাপ লক"), L.t("৩০ সেকেন্ড বাইরে থাকলে আবার পিন চাইবে"), !p.pin().isEmpty(), on -> {
            if (on) UI.prompt(a, L.t("৪-৮ অঙ্কের পিন দিন"), L.t("পিন"), "", true, s -> {
                String d = s.replaceAll("[^0-9০-৯]", ""); StringBuilder en = new StringBuilder(); for (char c : d.toCharArray()) en.append(c >= '০' && c <= '৯' ? (char) ('0' + (c - '০')) : c);
                if (en.length() < 4 || en.length() > 8) { UI.toast(a, L.t("৪ থেকে ৮ অঙ্ক দিন")); a.closeOverlay(); vault(a); return; }
                p.put("pin", en.toString()); UI.toast(a, L.t("পিন সেট হয়েছে")); a.refreshAll(); });
            else { p.put("pin", ""); a.refreshAll(); }
        }));
        l.addView(g2);

        l.addView(head(a, L.t("লক করা ফাইল")));
        LinearLayout g3 = UI.group(a);
        UI.addRow(g3, UI.navRow(a, "lock", Th.ink, L.t("সব লক করা ফাইল দেখুন"), UI.bn(Db.get(a).files("enc=1 AND folder NOT LIKE '/.trash%'", null, null).size()) + L.t("টি ফাইল"),
                v -> { a.closeOverlay(); a.select(1); ((CloudTab) a.tabs[1]).showFilter(6); }));
        l.addView(g3);
        a.overlay(L.t("প্রাইভেট ভল্ট"), Tools.scroll(a, l));
    }

    static void setPass(MainActivity a, Runnable done) {
        UI.prompt(a, L.t("এনক্রিপশন পাসওয়ার্ড"), L.t("কমপক্ষে ৬ অক্ষর"), "", true, s -> {
            if (s.length() < 6) { UI.toast(a, L.t("কমপক্ষে ৬ অক্ষর দিন")); return; }
            UI.prompt(a, L.t("আবার লিখুন"), L.t("একই পাসওয়ার্ড"), "", true, s2 -> {
                if (!s.equals(s2)) { UI.toast(a, L.t("দুটো মেলেনি")); return; }
                new Prefs(a).put("encPass", s); UI.toast(a, L.t("পাসওয়ার্ড সেট হয়েছে")); done.run();
            });
        });
    }

    public static void backup(MainActivity a) {
        LinearLayout l = page(a); Prefs p = new Prefs(a);
        LinearLayout g = UI.group(a);
        UI.addRow(g, UI.switchRow(a, "shield", L.t("অটো ব্যাকআপ"), L.t("নির্বাচিত ফোল্ডারের নতুন ফাইল নিজে থেকে ক্লাউডে যাবে"), p.autoBackup(), on -> {
            p.put("auto", on); Worker.schedule(a); if (on && p.backupDirs().isEmpty()) Tools.chooseDirs(a); a.refreshAll(); }));
        Set<String> dirs = p.backupDirs();
        UI.addRow(g, UI.navRow(a, "folder", Th.ink, L.t("ফোল্ডার বাছুন"), dirs.isEmpty() ? L.t("কোনো ফোল্ডার নেই") : UI.bn(dirs.size()) + L.t("টি ফোল্ডার"), v -> Tools.chooseDirs(a)));
        UI.addRow(g, UI.navRow(a, "upload", Th.ink, L.t("এখনই ব্যাকআপ করুন"), L.t("শেষ: ") + UI.ago(p.l("lastRun", 0)) + L.t(" · মোট ") + UI.bn(Db.get(a).backedCount()) + L.t("টি"), v -> Tools.backupNow(a)));
        l.addView(g);

        l.addView(head(a, L.t("শর্ত")));
        LinearLayout g2 = UI.group(a);
        UI.addRow(g2, UI.switchRow(a, "wifi", L.t("শুধু Wi-Fi-তে"), L.t("মোবাইল ডেটা খরচ হবে না"), p.wifiOnly(), on -> { p.put("wifi", on); Worker.schedule(a); }));
        UI.addRow(g2, UI.switchRow(a, "bolt", L.t("শুধু চার্জে থাকলে"), L.t("ব্যাটারি বাঁচাতে"), p.chargingOnly(), on -> { p.put("charging", on); Worker.schedule(a); }));
        LinearLayout ev = UI.col(a); ev.setPadding(UI.dp(a, 8), UI.dp(a, 10), UI.dp(a, 8), UI.dp(a, 12));
        ev.addView(UI.text(a, L.t("কতক্ষণ পরপর দেখবে"), 15.5f, Th.ink, Th.bold), UI.lpm(a, UI.WC, UI.WC, 0, 0, 0, 10));
        int[] hrs = {1, 6, 24}; int sel = p.backupHours() == 24 ? 2 : p.backupHours() == 6 ? 1 : 0;
        ev.addView(UI.segmented(a, new String[]{L.t("প্রতি ঘণ্টা"), L.t("৬ ঘণ্টা"), L.t("দিনে একবার")}, sel, i -> { p.put("every", hrs[i]); Worker.schedule(a); }));
        UI.addRow(g2, ev);
        l.addView(g2);
        l.addView(UI.text(a, L.t("ক্লাউডে \"ব্যাকআপ\" ফোল্ডারে উৎস ফোল্ডারের নামে সাজানো থাকবে। একই ফাইল দুবার আপলোড হবে না। ২ GB-এর বড় ফাইল নিজে থেকে ভাগ হয়ে যায়, ডাউনলোডে জোড়া লাগে।"), 12.5f, Th.sub, null), UI.lpm(a, UI.MP, UI.WC, 6, 12, 6, 0));
        a.overlay(L.t("অটো ব্যাকআপ"), Tools.scroll(a, l));
    }
}
