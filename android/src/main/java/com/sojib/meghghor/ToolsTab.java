package com.sojib.meghghor;

import android.os.Environment;
import android.os.StatFs;
import android.view.View;
import android.widget.*;

/** Tools: storage analyzer, clean up, files, cloud. */
public class ToolsTab extends MainActivity.Tab {
    TextView used, of, pct; UI.Bar bar;
    ToolsTab(MainActivity a) { super(a); }

    @Override View build() {
        ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false);
        LinearLayout l = UI.col(a); int p = UI.dp(a, 18); l.setPadding(p, UI.dp(a, 22), p, UI.dp(a, 120));
        sv.addView(l);
        LinearLayout top = UI.row(a);
        LinearLayout tc = UI.col(a);
        tc.addView(UI.title(a, L.t("টুলস"), 30));
        tc.addView(UI.text(a, L.t("জায়গা খালি করুন, ফাইল গুছিয়ে রাখুন"), 15, Th.sub, null));
        top.addView(tc, UI.lp(0, UI.WC, 1));
        View set = UI.darkBtn(a, "gear", L.t("সেটিংস")); set.setOnClickListener(v -> Settings.open(a));
        top.addView(set);
        l.addView(top, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 18));

        // analyzer hero
        LinearLayout hero = UI.col(a);
        hero.setBackground(UI.ripple(UI.round(Th.hero(), UI.dp(a, 30)), UI.dp(a, 30)));
        hero.setPadding(UI.dp(a, 18), UI.dp(a, 18), UI.dp(a, 18), UI.dp(a, 20));
        LinearLayout hr = UI.row(a);
        UI.IconView ic = new UI.IconView(a, "pie", 0xFFFFFFFF); ic.scale(0.45f); ic.setBackground(UI.round(0x22FFFFFF, UI.dp(a, 26)));
        hr.addView(ic, UI.lp(UI.dp(a, 52), UI.dp(a, 52)));
        LinearLayout ht = UI.col(a);
        ht.addView(UI.text(a, L.t("স্টোরেজ বিশ্লেষণ"), 17, 0xFFFFFFFF, Th.bold));
        ht.addView(UI.text(a, L.t("কী কত জায়গা নিচ্ছে দেখুন"), 13, 0xB3FFFFFF, null));
        hr.addView(ht, UI.lpm(a, 0, UI.WC, 14, 0, 0, 0)); ((LinearLayout.LayoutParams) ht.getLayoutParams()).weight = 1;
        UI.IconView ar = new UI.IconView(a, "next", 0xFFFFFFFF); ar.scale(0.38f); ar.setBackground(UI.round(0x22FFFFFF, UI.dp(a, 22)));
        hr.addView(ar, UI.lp(UI.dp(a, 44), UI.dp(a, 44)));
        hero.addView(hr);
        LinearLayout nums = UI.row(a); nums.setGravity(android.view.Gravity.BOTTOM);
        used = UI.text(a, "", 30, 0xFFFFFFFF, Th.bold); nums.addView(used);
        of = UI.text(a, "", 14, 0xB3FFFFFF, null); nums.addView(of, UI.lpm(a, 0, UI.WC, 8, 0, 0, UI.dp(a, 2) / 2)); ((LinearLayout.LayoutParams) of.getLayoutParams()).weight = 1;
        pct = UI.text(a, "", 18, 0xFFFFFFFF, Th.bold); nums.addView(pct);
        hero.addView(nums, UI.lpm(a, UI.MP, UI.WC, 0, 18, 0, 10));
        bar = new UI.Bar(a) {
            @Override protected void onDraw(android.graphics.Canvas c) {
                android.graphics.Paint pp = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG); float w = getWidth(), h = getHeight();
                pp.setColor(0x33FFFFFF); c.drawRoundRect(0, 0, w, h, h / 2, h / 2, pp); pp.setColor(0xFFFFFFFF); c.drawRoundRect(0, 0, Math.max(h, w * v), h, h / 2, h / 2, pp);
            }
        };
        hero.addView(bar, UI.lp(UI.MP, UI.dp(a, 8)));
        hero.setOnClickListener(v -> Tools.analyze(a));
        l.addView(hero, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 22));

        l.addView(head(L.t("পরিষ্কার")));
        LinearLayout g1 = UI.group(a);
        UI.addRow(g1, UI.navRow(a, "file", Th.ink, L.t("বড় ফাইল"), L.t("৫০ MB-এর বেশি, বড়গুলো আগে"), v -> Tools.bigFiles(a)));
        UI.addRow(g1, UI.navRow(a, "dup", Th.ink, L.t("ডুপ্লিকেট"), L.t("একই ফাইলের বাড়তি কপি"), v -> Tools.duplicates(a)));
        UI.addRow(g1, UI.navRow(a, "broom", Th.ink, L.t("জায়গা খালি করুন"), L.t("ক্লাউডে থাকা ছবি ফোন থেকে সরান"), v -> Tools.freeUp(a)));
        UI.addRow(g1, UI.navRow(a, "folder", Th.ink, L.t("খালি ফোল্ডার"), L.t("ভেতরে কিছু নেই এমন ফোল্ডার"), v -> Tools.emptyDirs(a)));
        UI.addRow(g1, UI.navRow(a, "trash", Th.ink, L.t("ক্যাশ পরিষ্কার"), L.t("অ্যাপের অস্থায়ী ফাইল"), v -> Tools.clearCache(a)));
        l.addView(g1, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 22));

        l.addView(head(L.t("ক্লাউড")));
        LinearLayout g2 = UI.group(a);
        UI.addRow(g2, UI.navRow(a, "list", Th.ink, L.t("আপলোড ও ডাউনলোড"), L.t("চলমান, ব্যর্থ ও সম্পন্ন কাজ"), v -> Tools.queue(a)));
        UI.addRow(g2, UI.navRow(a, "trash", Th.ink, L.t("রিসাইকেল বিন"), L.t("ফিরিয়ে আনুন বা স্থায়ীভাবে মুছুন"), v -> Tools.recycleBin(a)));
        UI.addRow(g2, UI.navRow(a, "sync", Th.ink, L.t("সিঙ্ক করুন"), L.t("অন্য ফোন বা Telegram-এর পরিবর্তন আনুন"), v -> Tools.syncNow(a)));
        UI.addRow(g2, UI.navRow(a, "shield", Th.ink, L.t("অটো ব্যাকআপ"), L.t("ফোল্ডার, Wi-Fi ও চার্জের শর্ত"), v -> Settings.backup(a)));
        l.addView(g2, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 22));

        l.addView(head(L.t("ফাইল")));
        LinearLayout g3 = UI.group(a);
        UI.addRow(g3, UI.navRow(a, "download", Th.ink, L.t("ডাউনলোড"), L.t("Download ফোল্ডার খুলুন"), v -> { a.select(3); ((FilesTab) a.tabs[3]).open("Download"); }));
        UI.addRow(g3, UI.navRow(a, "cloud", Th.ink, L.t("মেঘঘর থেকে নামানো"), "Download/Meghghor", v -> { a.select(3); ((FilesTab) a.tabs[3]).open("Download/Meghghor"); }));
        UI.addRow(g3, UI.navRow(a, "eye", Th.ink, L.t("লুকানো ফাইল"), L.t("ডট-ফাইল দেখান বা লুকান"), v -> Tools.hidden(a)));
        UI.addRow(g3, UI.navRow(a, "zip", Th.ink, L.t("জিপ ও আনজিপ"), L.t("ফোন ট্যাবে ফাইলে লম্বা চাপ দিন"), v -> a.select(3)));
        l.addView(g3);
        return sv;
    }

    TextView head(String s) { TextView t = UI.text(a, s, 16, Th.sub, Th.bold); t.setPadding(UI.dp(a, 6), 0, 0, UI.dp(a, 10)); return t; }

    @Override void refresh() {
        if (used == null) return;
        try {
            StatFs s = new StatFs(Environment.getExternalStorageDirectory().getAbsolutePath());
            long tot = s.getTotalBytes(), u = tot - s.getAvailableBytes();
            used.setText(UI.size(u)); of.setText("/ " + UI.size(tot) + L.t(" ব্যবহৃত")); pct.setText(UI.bn(Math.round(u * 100f / tot)) + "%"); bar.set(u / (float) tot);
        } catch (Exception ignored) {}
    }
}
