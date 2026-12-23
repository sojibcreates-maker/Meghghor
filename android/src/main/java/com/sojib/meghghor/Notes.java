package com.sojib.meghghor;

import android.app.Dialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;

/** Cloud notes: plain text files in the cloud's "নোট" folder, so they follow the user to any phone. */
public class Notes {
    static final String FOLDER = "/নোট";

    public static void open(MainActivity a) {
        LinearLayout box = UI.col(a); int pd = UI.dp(a, 18); box.setPadding(pd, 0, pd, UI.dp(a, 24));
        LinearLayout add = UI.btn(a, "plus", L.t("নতুন নোট"), 0);
        add.setOnClickListener(v -> edit(a, null, ""));
        box.addView(add, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 14));
        List<Db.F> fs = Db.get(a).files("folder=?", new String[]{FOLDER}, "date DESC");
        if (fs.isEmpty()) {
            TextView t = UI.text(a, L.t("এখনো কোনো নোট নেই। পাসওয়ার্ডের ইঙ্গিত, ঠিকানা, জরুরি তথ্য লিখে রাখুন; সব ফোনে পাবেন।"), 14, Th.sub, null);
            t.setGravity(Gravity.CENTER); box.addView(t, UI.lpm(a, UI.MP, UI.WC, 10, 40, 10, 0));
        } else {
            LinearLayout g = UI.group(a);
            for (Db.F f : fs) {
                String title = f.name.endsWith(".txt") ? f.name.substring(0, f.name.length() - 4) : f.name;
                UI.addRow(g, UI.navRow(a, "edit", Th.ink, title, UI.date(f.date) + (f.enc ? " · 🔒" : ""), v -> a.fetchThen(f, file -> {
                    try { edit(a, f, read(file)); } catch (IOException e) { UI.toast(a, e.getMessage()); }
                })));
            }
            box.addView(g);
        }
        a.overlay(L.t("নোট"), Tools.scroll(a, box));
    }

    static String read(File f) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) { String l; while ((l = r.readLine()) != null) sb.append(l).append('\n'); }
        return sb.toString().replaceAll("\n$", "");
    }

    /** Editor; saving uploads a new version and moves the old one to the recycle bin. */
    static void edit(MainActivity a, Db.F old, String text) {
        LinearLayout box = UI.col(a); int pd = UI.dp(a, 18); box.setPadding(pd, 0, pd, UI.dp(a, 18));
        String t0 = old == null ? "" : old.name.replaceAll("\\.txt$", "");
        EditText title = UI.input(a, L.t("শিরোনাম"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        title.setText(t0); title.setTextSize(20); title.setTypeface(Th.bold);
        title.setBackground(UI.round(Th.surface, UI.dp(a, 20)));
        box.addView(title, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 10));
        EditText body = UI.input(a, L.t("এখানে লিখুন…"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        body.setSingleLine(false); body.setGravity(Gravity.TOP); body.setMinLines(10); body.setText(text);
        body.setBackground(UI.round(Th.surface, UI.dp(a, 22))); body.setPadding(UI.dp(a, 18), UI.dp(a, 16), UI.dp(a, 18), UI.dp(a, 16));
        box.addView(body, UI.lp(UI.MP, 0, 1));
        LinearLayout row = UI.row(a);
        LinearLayout save = UI.btn(a, "check", L.t("সংরক্ষণ"), 0);
        row.addView(save, UI.lp(0, UI.WC, 1));
        if (old != null) { LinearLayout del = UI.btn(a, "trash", L.t("মুছুন"), 3); row.addView(del, UI.lpm(a, UI.WC, UI.WC, 10, 0, 0, 0));
            del.setOnClickListener(v -> Tools.work(a, L.t("মুছছে…"), () -> Cloud.trash(a, Collections.singletonList(old)), () -> { a.closeOverlay(); a.closeOverlay(); open(a); })); }
        box.addView(row, UI.lpm(a, UI.MP, UI.WC, 0, 12, 0, 0));
        save.setOnClickListener(v -> {
            String tt = title.getText().toString().trim().replace("/", "-"); String bt = body.getText().toString();
            if (tt.isEmpty()) tt = bt.trim().split("\n")[0]; if (tt.length() > 40) tt = tt.substring(0, 40);
            if (tt.isEmpty()) { UI.toast(a, L.t("কিছু লেখা হয়নি")); return; }
            final String name = tt + ".txt";
            Tools.work(a, L.t("সংরক্ষণ হচ্ছে…"), () -> {
                File dir = new File(a.getCacheDir(), "notes/" + System.nanoTime()); dir.mkdirs();
                File f = new File(dir, name);
                try (Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8")) { w.write(bt); }
                Db.get(a).putFolder(FOLDER, 5);
                Db.Q q = new Db.Q(); q.kind = 0; q.path = f.getAbsolutePath(); q.folder = FOLDER; q.name = name; q.size = f.length();
                String e = Cloud.upload(a, q, (p, s) -> {});
                if (e != null) return e;
                if (old != null) Cloud.trash(a, Collections.singletonList(old));
                return null;
            }, () -> { UI.toast(a, L.t("নোট সেভ হয়েছে ✓")); a.closeOverlay(); a.closeOverlay(); open(a); });
        });
        a.overlay(old == null ? L.t("নতুন নোট") : t0, box);
    }
}
