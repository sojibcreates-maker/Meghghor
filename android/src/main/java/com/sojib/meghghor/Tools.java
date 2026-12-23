package com.sojib.meghghor;

import android.app.Dialog;
import android.app.PendingIntent;
import android.content.ContentUris;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Tools screens (overlays) and file helpers. */
public class Tools {

    // ------------------------------------------------------------------ cloud
    public static void syncNow(MainActivity a) {
        Dialog d = UI.progress(a, L.t("ক্লাউড সিঙ্ক হচ্ছে…")); d.show();
        new Thread(() -> { String e = Cloud.sync(a, (f, s) -> {});
            a.runOnUiThread(() -> { d.dismiss(); UI.toast(a, e == null ? L.t("সিঙ্ক সম্পন্ন · ") + UI.bn(Db.get(a).cloudStats()[0]) + L.t("টি ফাইল") : e); a.refreshAll(); }); }).start();
    }

    public static void backupNow(MainActivity a) {
        Prefs p = new Prefs(a);
        if (p.backupDirs().isEmpty()) { UI.toast(a, L.t("আগে ব্যাকআপের ফোল্ডার বেছে নিন")); chooseDirs(a); return; }
        if (!a.hasAllFiles()) { UI.toast(a, L.t("ফোল্ডার পড়তে \"All files access\" অনুমতি দিন")); a.askAllFiles(); return; }
        Dialog d = UI.progress(a, L.t("নতুন ফাইল খোঁজা হচ্ছে…")); d.show();
        new Thread(() -> { int n = Backup.scan(a);
            a.runOnUiThread(() -> { d.dismiss(); UI.toast(a, n == 0 ? L.t("সব কিছু আগেই ব্যাকআপ হয়ে আছে ✓") : UI.bn(n) + L.t("টি নতুন ফাইল আপলোড হচ্ছে")); Worker.kick(a); a.refreshAll(); }); }).start();
    }

    public static void chooseDirs(MainActivity a) {
        if (!a.hasAllFiles()) { UI.toast(a, L.t("ফোল্ডার দেখতে \"All files access\" অনুমতি দিন")); a.askAllFiles(); return; }
        Prefs p = new Prefs(a);
        Set<String> chosen = p.backupDirs();
        LinearLayout l = UI.col(a); int pd = UI.dp(a, 18); l.setPadding(pd, 0, pd, UI.dp(a, 24));
        l.addView(UI.text(a, L.t("যে ফোল্ডারগুলোতে নতুন ছবি, ভিডিও বা ফাইল এলে নিজে থেকে মেঘঘরে চলে যাবে। ক্লাউডে \"ব্যাকআপ\" ফোল্ডারে সাজানো থাকবে।"), 13.5f, Th.sub, null), UI.lpm(a, UI.MP, UI.WC, 4, 0, 0, 14));
        LinearLayout g = UI.group(a);
        List<String[]> av = Backup.available();
        for (String c : chosen) { boolean known = false; for (String[] x : av) if (x[1].equals(c)) known = true; if (!known) av.add(new String[]{new File(c).getName(), c}); }
        for (String[] d : av) {
            String rel = d[1].replace(Worker.root().getAbsolutePath(), "");
            UI.addRow(g, UI.switchRow(a, "folder", d[0], rel, chosen.contains(d[1]), on -> {
                Set<String> s = p.backupDirs(); if (on) s.add(d[1]); else s.remove(d[1]); p.backupDirs(s);
                if (on && !p.autoBackup()) { p.put("auto", true); Worker.schedule(a); }
            }));
        }
        l.addView(g);
        l.addView(UI.text(a, L.t("অন্য যেকোনো ফোল্ডার যোগ করতে \"ফোন\" ট্যাবে ফোল্ডারে লম্বা চাপ দিয়ে \"অটো ব্যাকআপে যোগ করুন\" বেছে নিন।"), 12.5f, Th.sub, null), UI.lpm(a, UI.MP, UI.WC, 4, 14, 0, 0));
        a.overlay(L.t("ব্যাকআপ ফোল্ডার"), scroll(a, l));
    }

    public static void queue(MainActivity a) {
        LinearLayout box = UI.col(a); int pd = UI.dp(a, 18); box.setPadding(pd, 0, pd, UI.dp(a, 24));
        LinearLayout acts = UI.row(a);
        LinearLayout retry = UI.btn(a, "refresh", L.t("আবার চেষ্টা"), 0);
        LinearLayout pause = UI.btn(a, "pause", L.t("থামান"), 1);
        LinearLayout clear = UI.btn(a, "check", L.t("সম্পন্ন মুছুন"), 1);
        acts.addView(retry); acts.addView(pause, UI.lpm(a, UI.WC, UI.WC, 8, 0, 8, 0)); acts.addView(clear);
        HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); hs.addView(acts);
        box.addView(hs, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 14));
        LinearLayout list = UI.col(a); box.addView(list);
        Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            list.removeAllViews();
            List<Db.Q> qs = Db.get(a).queue(null);
            if (qs.isEmpty()) { TextView t = UI.text(a, L.t("কোনো কাজ নেই ✓"), 15, Th.sub, null); t.setGravity(Gravity.CENTER); list.addView(t, UI.lpm(a, UI.MP, UI.WC, 0, 60, 0, 0)); return; }
            Collections.reverse(qs);
            LinearLayout g = UI.group(a);
            int shown = 0;
            for (Db.Q q : qs) {
                if (shown++ > 300) break;
                LinearLayout r = UI.row(a); r.setPadding(UI.dp(a, 8), UI.dp(a, 10), UI.dp(a, 4), UI.dp(a, 10));
                String st = q.status == Db.DONE ? "check" : q.status == Db.FAIL ? "info" : q.status == Db.PAUSE ? "pause" : q.kind == 0 ? "upload" : "download";
                int col = q.status == Db.DONE ? Th.ok : q.status == Db.FAIL ? Th.err : Th.ink;
                r.addView(UI.badge(a, st, col, 40));
                LinearLayout tc = UI.col(a);
                TextView n = UI.text(a, q.name, 14, Th.ink, Th.bold); n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE); tc.addView(n);
                String s = UI.size(q.size) + " · " + (q.status == Db.DONE ? L.t("সম্পন্ন") : q.status == Db.FAIL ? L.t("ব্যর্থ: ") + q.err : q.status == Db.RUN ? L.t("চলছে ") + UI.bn(Math.round(q.progress * 100)) + "%" : q.status == Db.PAUSE ? L.t("থামানো") : L.t("অপেক্ষায়"))
                        + (q.auto ? L.t(" · অটো") : "");
                TextView sv = UI.text(a, s, 12, q.status == Db.FAIL ? Th.err : Th.sub, null); sv.setMaxLines(2); tc.addView(sv);
                if (q.status == Db.RUN) { UI.Bar b = new UI.Bar(a); b.set(q.progress); tc.addView(b, UI.lpm(a, UI.MP, UI.dp(a, 5), 0, 6, 0, 0)); }
                r.addView(tc, UI.lpm(a, 0, UI.WC, 12, 0, 0, 0)); ((LinearLayout.LayoutParams) tc.getLayoutParams()).weight = 1;
                if (q.status != Db.RUN) { View x = UI.iconBtn(a, "close", L.t("সরান"), Th.sub); x.setOnClickListener(v -> { Db.get(a).removeJob(q.id); paint[0].run(); }); r.addView(x); }
                UI.addRow(g, r);
            }
            list.addView(g);
        };
        retry.setOnClickListener(v -> { Db.get(a).retryFailed(); Worker.kick(a); paint[0].run(); });
        pause.setOnClickListener(v -> { Db.get(a).pauseAll(); Worker.requestStop(); paint[0].run(); });
        clear.setOnClickListener(v -> { Db.get(a).clearDone(); paint[0].run(); });
        paint[0].run();
        Worker.L l = new Worker.L() { long last; public void changed(Db.Q c, float p, String s) { long n = System.currentTimeMillis(); if (n - last > 1500 || c == null) { last = n; paint[0].run(); } } };
        Worker.listen(l);
        box.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View v) {}
            public void onViewDetachedFromWindow(View v) { Worker.unlisten(l); }
        });
        a.overlay(L.t("আপলোড ও ডাউনলোড"), scroll(a, box));
    }

    public static void recycleBin(MainActivity a) {
        LinearLayout box = UI.col(a); int pd = UI.dp(a, 18); box.setPadding(pd, 0, pd, UI.dp(a, 24));
        List<Db.F> fs = Db.get(a).files("folder LIKE '/.trash%'", null, "date DESC");
        box.addView(UI.text(a, L.t("মুছে ফেলা ফাইল এখানে থাকে। ফিরিয়ে আনতে পারবেন, বা স্থায়ীভাবে Telegram থেকে মুছতে পারবেন।"), 13.5f, Th.sub, null), UI.lpm(a, UI.MP, UI.WC, 4, 0, 0, 14));
        if (fs.isEmpty()) { TextView t = UI.text(a, L.t("রিসাইকেল বিন খালি"), 15, Th.sub, null); t.setGravity(Gravity.CENTER); box.addView(t, UI.lpm(a, UI.MP, UI.WC, 0, 50, 0, 0)); }
        else {
            LinearLayout acts = UI.row(a);
            LinearLayout rest = UI.btn(a, "refresh", L.t("সব ফিরিয়ে আনুন"), 1);
            LinearLayout empty = UI.btn(a, "trash", L.t("বিন খালি করুন"), 3);
            acts.addView(rest, UI.lp(0, UI.WC, 1)); acts.addView(empty, UI.lpm(a, 0, UI.WC, 10, 0, 0, 0)); ((LinearLayout.LayoutParams) empty.getLayoutParams()).weight = 1;
            box.addView(acts, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 14));
            rest.setOnClickListener(v -> work(a, L.t("ফিরিয়ে আনা হচ্ছে…"), () -> Cloud.restore(a, fs), () -> { a.closeOverlay(); recycleBin(a); }));
            empty.setOnClickListener(v -> UI.confirm(a, L.t("স্থায়ীভাবে মুছবেন?"), UI.bn(fs.size()) + L.t("টি ফাইল Telegram থেকেও মুছে যাবে। আর ফেরত আনা যাবে না।"), L.t("মুছুন"), true,
                    () -> work(a, L.t("মুছছে…"), () -> Cloud.delete(a, fs), () -> { a.closeOverlay(); recycleBin(a); })));
            LinearLayout g = UI.group(a);
            for (Db.F f : fs) {
                LinearLayout r = UI.row(a); r.setPadding(UI.dp(a, 8), UI.dp(a, 10), UI.dp(a, 4), UI.dp(a, 10));
                r.addView(UI.badge(a, f.icon(), Icons.colorFor(f.icon()), 40));
                LinearLayout tc = UI.col(a);
                TextView n = UI.text(a, f.name, 14, Th.ink, Th.bold); n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE); tc.addView(n);
                tc.addView(UI.text(a, UI.size(f.size) + " · " + f.folder.substring(7), 12, Th.sub, null));
                r.addView(tc, UI.lpm(a, 0, UI.WC, 12, 0, 0, 0)); ((LinearLayout.LayoutParams) tc.getLayoutParams()).weight = 1;
                View back = UI.iconBtn(a, "refresh", L.t("ফিরিয়ে আনুন"), Th.ink);
                back.setOnClickListener(v -> work(a, L.t("ফিরিয়ে আনা হচ্ছে…"), () -> Cloud.restore(a, Collections.singletonList(f)), () -> { a.closeOverlay(); recycleBin(a); }));
                r.addView(back);
                UI.addRow(g, r);
            }
            box.addView(g);
        }
        a.overlay(L.t("রিসাইকেল বিন"), scroll(a, box));
    }

    /** Lets the user pick a cloud folder. */
    public static void pickCloudFolder(MainActivity a, String start, UI.StrCb cb) {
        final String[] cur = {start == null || start.startsWith("/.trash") ? "/" : start};
        LinearLayout l = UI.col(a);
        TextView title = UI.title(a, "", 17); l.addView(title);
        LinearLayout list = UI.col(a); l.addView(list, UI.lpm(a, UI.MP, UI.WC, 0, 10, 0, 10));
        LinearLayout r = UI.row(a); r.setGravity(Gravity.END);
        LinearLayout up = UI.btn(a, "back", L.t("উপরে"), 2); LinearLayout ok = UI.btn(a, "check", L.t("এখানে"), 0);
        r.addView(up); r.addView(ok, UI.lpm(a, UI.WC, UI.WC, 10, 0, 0, 0)); l.addView(r);
        Dialog d = UI.sheet(a, l);
        Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            title.setText(L.t("সরান: ") + (cur[0].equals("/") ? L.t("আমার ক্লাউড") : cur[0]));
            list.removeAllViews();
            for (String f : Db.get(a).subFolders(cur[0])) {
                LinearLayout row = UI.navRow(a, "folder", Th.ink, L.folder(f.substring(f.lastIndexOf('/') + 1)), null, v -> { cur[0] = f; paint[0].run(); });
                list.addView(row);
            }
            LinearLayout nf = UI.navRow(a, "plus", Th.ink, L.t("নতুন ফোল্ডার"), null, v -> UI.prompt(a, L.t("নতুন ফোল্ডার"), L.t("নাম"), "", false, s -> {
                if (s.isEmpty() || s.contains("/")) return; String np = (cur[0].equals("/") ? "" : cur[0]) + "/" + s; Db.get(a).putFolder(np, 0); cur[0] = np; paint[0].run(); }));
            list.addView(nf);
        };
        up.setOnClickListener(v -> { int i = cur[0].lastIndexOf('/'); cur[0] = i <= 0 ? "/" : cur[0].substring(0, i); paint[0].run(); });
        ok.setOnClickListener(v -> { d.dismiss(); cb.on(cur[0]); });
        paint[0].run(); d.show();
    }

    // ------------------------------------------------------------------ phone tools
    public static void analyze(MainActivity a) {
        if (!a.hasAllFiles()) { a.askAllFiles(); return; }
        LinearLayout box = UI.col(a); int pd = UI.dp(a, 18); box.setPadding(pd, 0, pd, UI.dp(a, 24));
        TextView wait = UI.text(a, L.t("হিসাব করা হচ্ছে…"), 15, Th.sub, null); box.addView(wait);
        a.overlay(L.t("স্টোরেজ বিশ্লেষণ"), scroll(a, box));
        new Thread(() -> {
            long[] cat = new long[7]; // image, video, audio, doc, apk, zip, other
            int[] cnt = new int[7];
            ArrayDeque<File> st = new ArrayDeque<>(); st.push(Worker.root());
            HashMap<String, Long> top = new HashMap<>();
            int guard = 0;
            while (!st.isEmpty() && guard++ < 200000) {
                File d = st.pop(); File[] ls = d.listFiles(); if (ls == null) continue;
                for (File f : ls) {
                    if (f.isDirectory()) { st.push(f); continue; }
                    String ic = Icons.forFile(f.getName(), null);
                    int k = ic.equals("image") ? 0 : ic.equals("video") ? 1 : ic.equals("music") ? 2 : ic.equals("doc") ? 3 : ic.equals("apk") ? 4 : ic.equals("zip") ? 5 : 6;
                    cat[k] += f.length(); cnt[k]++;
                    String rel = f.getAbsolutePath().substring(Worker.root().getAbsolutePath().length());
                    String first = rel.length() > 1 ? rel.substring(1).split("/")[0] : rel;
                    if (rel.indexOf('/', 1) > 0) top.put(first, top.getOrDefault(first, 0L) + f.length());
                }
            }
            a.runOnUiThread(() -> {
                box.removeView(wait);
                String[] names = {L.t("ছবি"), L.t("ভিডিও"), L.t("অডিও"), L.t("ডকুমেন্ট"), L.t("অ্যাপ (APK)"), L.t("আর্কাইভ"), L.t("অন্যান্য")};
                String[] icons = {"image", "video", "music", "doc", "apk", "zip", "file"};
                long total = 0; for (long c : cat) total += c;
                LinearLayout hero = UI.col(a); hero.setBackground(UI.round(Th.hero(), UI.dp(a, 28)));
                hero.setPadding(UI.dp(a, 20), UI.dp(a, 18), UI.dp(a, 20), UI.dp(a, 20));
                hero.addView(UI.text(a, L.t("ফাইলগুলো মোট"), 14, 0xB3FFFFFF, null));
                hero.addView(UI.text(a, UI.size(total), 32, 0xFFFFFFFF, Th.bold));
                LinearLayout stack = UI.row(a);
                for (int i = 0; i < 7; i++) if (cat[i] > 0) { View v = new View(a); v.setBackgroundColor(i == 6 ? 0xFF6B7280 : Icons.colorFor(icons[i])); stack.addView(v, UI.lp(0, UI.dp(a, 10), Math.max(0.01f, cat[i] / (float) Math.max(1, total)))); }
                stack.setBackground(UI.round(0x22FFFFFF, UI.dp(a, 5))); stack.setClipToOutline(true);
                hero.addView(stack, UI.lpm(a, UI.MP, UI.dp(a, 10), 0, 14, 0, 0));
                box.addView(hero, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 16));
                LinearLayout g = UI.group(a);
                for (int i = 0; i < 7; i++) {
                    LinearLayout r = UI.row(a); r.setPadding(UI.dp(a, 8), UI.dp(a, 10), UI.dp(a, 8), UI.dp(a, 10));
                    r.addView(UI.badge(a, icons[i], Icons.colorFor(icons[i]), 42));
                    LinearLayout tc = UI.col(a); tc.addView(UI.text(a, names[i], 15, Th.ink, Th.bold)); tc.addView(UI.text(a, UI.bn(cnt[i]) + L.t("টি ফাইল"), 12, Th.sub, null));
                    r.addView(tc, UI.lpm(a, 0, UI.WC, 12, 0, 0, 0)); ((LinearLayout.LayoutParams) tc.getLayoutParams()).weight = 1;
                    r.addView(UI.text(a, UI.size(cat[i]), 14, Th.ink, Th.bold));
                    UI.addRow(g, r);
                }
                box.addView(g);
                box.addView(UI.title(a, L.t("সবচেয়ে বড় ফোল্ডার"), 19), UI.lpm(a, UI.MP, UI.WC, 4, 22, 0, 10));
                List<Map.Entry<String, Long>> es = new ArrayList<>(top.entrySet());
                Collections.sort(es, (x, y) -> Long.compare(y.getValue(), x.getValue()));
                LinearLayout g2 = UI.group(a);
                for (int i = 0; i < Math.min(8, es.size()); i++) {
                    Map.Entry<String, Long> e = es.get(i);
                    UI.addRow(g2, UI.navRow(a, "folder", Th.ink, e.getKey(), UI.size(e.getValue()), v -> { a.closeOverlay(); a.select(3); ((FilesTab) a.tabs[3]).open(e.getKey()); }));
                }
                box.addView(g2);
            });
        }).start();
    }

    public static void bigFiles(MainActivity a) {
        if (!a.hasAllFiles()) { a.askAllFiles(); return; }
        runFind(a, L.t("বড় ফাইল খোঁজা হচ্ছে…"), () -> {
            List<File> out = new ArrayList<>();
            walk(Worker.root(), f -> { if (f.length() > 50L * 1024 * 1024) out.add(f); });
            Collections.sort(out, (x, y) -> Long.compare(y.length(), x.length()));
            return out.size() > 200 ? out.subList(0, 200) : out;
        }, l -> fileList(a, L.t("বড় ফাইল (৫০ MB+)"), l, true));
    }

    public static void duplicates(MainActivity a) {
        if (!a.hasAllFiles()) { a.askAllFiles(); return; }
        runFind(a, L.t("একই ফাইল খোঁজা হচ্ছে…"), () -> {
            HashMap<Long, List<File>> bySize = new HashMap<>();
            walk(Worker.root(), f -> { long s = f.length(); if (s > 10 * 1024) { List<File> l = bySize.get(s); if (l == null) bySize.put(s, l = new ArrayList<>()); l.add(f); } });
            List<File> dups = new ArrayList<>();
            for (List<File> same : bySize.values()) {
                if (same.size() < 2) continue;
                HashMap<String, List<File>> byHash = new HashMap<>();
                for (File f : same) { String h = Cloud.quickHash(f); List<File> l = byHash.get(h); if (l == null) byHash.put(h, l = new ArrayList<>()); l.add(f); }
                for (List<File> g : byHash.values()) if (g.size() > 1) {
                    Collections.sort(g, (x, y) -> Long.compare(x.lastModified(), y.lastModified()));
                    dups.addAll(g.subList(1, g.size())); // keep the oldest copy
                }
            }
            Collections.sort(dups, (x, y) -> Long.compare(y.length(), x.length()));
            return dups;
        }, l -> fileList(a, L.t("ডুপ্লিকেট কপি"), l, true));
    }

    public static void emptyDirs(MainActivity a) {
        if (!a.hasAllFiles()) { a.askAllFiles(); return; }
        runFind(a, L.t("খালি ফোল্ডার খোঁজা হচ্ছে…"), () -> {
            List<File> out = new ArrayList<>();
            ArrayDeque<File> st = new ArrayDeque<>(); st.push(Worker.root());
            File android = new File(Worker.root(), "Android");
            while (!st.isEmpty()) { File d = st.pop(); File[] ls = d.listFiles(); if (ls == null) continue;
                if (ls.length == 0 && !d.equals(Worker.root())) out.add(d);
                for (File f : ls) if (f.isDirectory() && !f.equals(android)) st.push(f); }
            return out;
        }, l -> fileList(a, L.t("খালি ফোল্ডার"), l, true));
    }

    public static void hidden(MainActivity a) {
        Prefs p = new Prefs(a); boolean on = !p.showHidden(); p.put("hidden", on);
        UI.toast(a, on ? L.t("লুকানো ফাইল এখন দেখা যাবে") : L.t("লুকানো ফাইল আবার লুকানো হলো")); a.refreshAll();
    }

    public static void clearCache(MainActivity a) {
        long size = dirSize(a.getCacheDir()) + dirSize(new File(a.getFilesDir(), "tdfiles"));
        UI.confirm(a, L.t("ক্যাশ পরিষ্কার"), UI.size(size) + L.t(" অস্থায়ী ফাইল আছে (খোলা ফাইলের কপি, থাম্বনেইল)। আপনার ক্লাউডের কিছু মুছবে না।"), L.t("পরিষ্কার করুন"), false, () -> {
            work(a, L.t("পরিষ্কার হচ্ছে…"), () -> {
                for (String s : new String[]{"open", "dl", "up"}) deleteTree(new File(a.getCacheDir(), s));
                org.drinkless.tdlib.TdApi.OptimizeStorage o = new org.drinkless.tdlib.TdApi.OptimizeStorage();
                o.size = 0; o.ttl = 0; o.count = 0; o.immunityDelay = 0; o.chatLimit = 0;
                Tg.get(a).call(o, 120);
                Thumbs.cache.evictAll();
                return null;
            }, () -> UI.toast(a, UI.size(size) + L.t(" খালি হয়েছে")));
        });
    }

    /** Photos and videos already in the cloud, offered for deletion from the phone. */
    public static void freeUp(MainActivity a) {
        if (!a.hasMedia()) { a.askMedia(); return; }
        runFind(a, L.t("ব্যাকআপ হওয়া ছবি খোঁজা হচ্ছে…"), () -> {
            HashSet<String> bk = Db.get(a).backedPaths();
            List<File> out = new ArrayList<>();
            for (String p : bk) { File f = new File(p); String ic = Icons.forFile(f.getName(), null); if ((ic.equals("image") || ic.equals("video")) && f.exists()) out.add(f); }
            Collections.sort(out, (x, y) -> Long.compare(y.length(), x.length()));
            return out;
        }, l -> {
            long sum = 0; for (File f : l) sum += f.length();
            if (l.isEmpty()) { UI.toast(a, L.t("ব্যাকআপ হওয়া কোনো ছবি ফোনে নেই। আগে ব্যাকআপ চালু করুন।")); return; }
            fileList(a, UI.size(sum) + L.t(" খালি করা যাবে"), l, true);
        });
    }

    public static void deleteLocalMedia(MainActivity a, List<GalleryTab.M> ms, Set<String> backed, Runnable done) {
        List<GalleryTab.M> safe = new ArrayList<>(); int notBacked = 0;
        for (GalleryTab.M m : ms) if (m.path != null && backed.contains(m.path)) safe.add(m); else notBacked++;
        if (safe.isEmpty()) { UI.toast(a, L.t("নির্বাচিতগুলো এখনো ব্যাকআপ হয়নি, তাই মোছা হলো না")); return; }
        String msg = UI.bn(safe.size()) + L.t("টি ছবি/ভিডিও ফোন থেকে মুছবে, মেঘঘর ক্লাউডে থেকে যাবে।") + (notBacked > 0 ? "\n" + UI.bn(notBacked) + L.t("টি ব্যাকআপ না হওয়ায় বাদ।") : "");
        UI.confirm(a, L.t("ফোন থেকে মুছবেন?"), msg, L.t("মুছুন"), true, () -> {
            List<Uri> uris = new ArrayList<>();
            for (GalleryTab.M m : safe) uris.add(ContentUris.withAppendedId(m.video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI, m.id));
            deleteUris(a, uris, done);
        });
    }

    static void deleteUris(MainActivity a, List<Uri> uris, Runnable done) {
        if (Build.VERSION.SDK_INT >= 30 && !a.hasAllFiles()) {
            try { PendingIntent pi = MediaStore.createDeleteRequest(a.getContentResolver(), uris); a.deleteCb = done;
                a.startIntentSenderForResult(pi.getIntentSender(), MainActivity.REQ_DELETE, null, 0, 0, 0); return; } catch (Exception ignored) {}
        }
        work(a, L.t("মুছছে…"), () -> { for (Uri u : uris) try { a.getContentResolver().delete(u, null, null); } catch (Exception ignored) {} return null; }, done);
    }

    /** Generic selectable list of phone files with delete / upload / open. */
    public static void fileList(MainActivity a, String title, List<File> files, boolean preselect) {
        LinearLayout box = UI.col(a); int pd = UI.dp(a, 18); box.setPadding(pd, 0, pd, UI.dp(a, 24));
        if (files.isEmpty()) { TextView t = UI.text(a, L.t("কিছু পাওয়া যায়নি ✓"), 15, Th.sub, null); t.setGravity(Gravity.CENTER); box.addView(t, UI.lpm(a, UI.MP, UI.WC, 0, 60, 0, 0)); a.overlay(title, box); return; }
        LinkedHashSet<File> sel = new LinkedHashSet<>(); if (preselect) sel.addAll(files);
        TextView sum = UI.text(a, "", 13.5f, Th.sub, Th.bold);
        LinearLayout acts = UI.row(a);
        LinearLayout up = UI.btn(a, "cloudup", L.t("ক্লাউডে"), 1), del = UI.btn(a, "trash", L.t("মুছুন"), 3), all = UI.btn(a, "select", L.t("সব"), 2);
        acts.addView(all); acts.addView(up, UI.lpm(a, UI.WC, UI.WC, 8, 0, 8, 0)); acts.addView(del);
        box.addView(acts, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 8));
        box.addView(sum, UI.lpm(a, UI.MP, UI.WC, 4, 0, 0, 10));
        Runnable count = () -> { long s = 0; for (File f : sel) s += f.isDirectory() ? 0 : f.length(); sum.setText(UI.bn(sel.size()) + "/" + UI.bn(files.size()) + L.t(" নির্বাচিত · ") + UI.size(s)); };
        ListView lv = new ListView(a); lv.setDivider(null);
        BaseAdapter ad = new BaseAdapter() {
            public int getCount() { return files.size(); }
            public Object getItem(int i) { return files.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup p) {
                File f = files.get(i);
                LinearLayout r = UI.row(a); r.setPadding(UI.dp(a, 12), UI.dp(a, 10), UI.dp(a, 12), UI.dp(a, 10));
                r.setBackground(UI.round(Th.surface, UI.dp(a, 20), UI.dp(a, sel.contains(f) ? 2 : 0), Th.ink));
                String ic = f.isDirectory() ? "folder" : Icons.forFile(f.getName(), null);
                FrameLayout pic = new FrameLayout(a); pic.addView(UI.badge(a, ic, f.isDirectory() ? Th.ink : Icons.colorFor(ic), 44));
                if (ic.equals("image") || ic.equals("video")) { ImageView im = new ImageView(a); im.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    im.setBackground(UI.round(0, UI.dp(a, 12))); im.setClipToOutline(true); pic.addView(im, new FrameLayout.LayoutParams(UI.dp(a, 44), UI.dp(a, 44))); Thumbs.file(im, f); }
                r.addView(pic, UI.lp(UI.dp(a, 44), UI.dp(a, 44)));
                LinearLayout tc = UI.col(a);
                TextView n = UI.text(a, f.getName(), 14, Th.ink, Th.bold); n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE); tc.addView(n);
                TextView pth = UI.text(a, (f.isDirectory() ? "" : UI.size(f.length()) + " · ") + f.getParent().replace(Worker.root().getAbsolutePath(), "📱"), 11.5f, Th.sub, null);
                pth.setSingleLine(true); pth.setEllipsize(android.text.TextUtils.TruncateAt.START); tc.addView(pth);
                r.addView(tc, UI.lpm(a, 0, UI.WC, 12, 0, 0, 0)); ((LinearLayout.LayoutParams) tc.getLayoutParams()).weight = 1;
                UI.Toggle t = new UI.Toggle(a, sel.contains(f)); r.addView(t, UI.lp(UI.dp(a, 44), UI.dp(a, 26)));
                r.setOnClickListener(v -> { if (!sel.remove(f)) sel.add(f); notifyDataSetChanged(); count.run(); });
                r.setOnLongClickListener(v -> { if (f.isFile()) a.openLocal(f); return true; });
                LinearLayout w = UI.col(a); w.setPadding(0, 0, 0, UI.dp(a, 8)); w.addView(r); return w;
            }
        };
        lv.setAdapter(ad);
        box.addView(lv, UI.lp(UI.MP, 0, 1));
        all.setOnClickListener(v -> { if (sel.size() == files.size()) sel.clear(); else sel.addAll(files); ad.notifyDataSetChanged(); count.run(); });
        up.setOnClickListener(v -> { Db db = Db.get(a); int n = 0; for (File f : sel) if (f.isFile() && !db.queued(f.getAbsolutePath())) { db.enqueue(0, f.getAbsolutePath(), "/", f.getName(), f.length(), false, 0); n++; }
            Worker.kick(a); UI.toast(a, UI.bn(n) + L.t("টি আপলোড তালিকায়")); });
        del.setOnClickListener(v -> { if (sel.isEmpty()) return; List<File> ds = new ArrayList<>(sel);
            UI.confirm(a, UI.bn(ds.size()) + L.t("টি মুছবেন?"), L.t("ফোন থেকে স্থায়ীভাবে মুছে যাবে।"), L.t("মুছুন"), true, () ->
                    work(a, L.t("মুছছে…"), () -> { for (File f : ds) deleteTree(f); return null; }, () -> { files.removeAll(ds); sel.removeAll(ds); ad.notifyDataSetChanged(); count.run(); a.refreshAll(); })); });
        count.run();
        a.overlay(title, box);
    }

    // ------------------------------------------------------------------ helpers
    interface Find { List<File> run() throws Exception; }
    interface Got { void on(List<File> l); }
    interface Work { String run() throws Exception; }
    interface Visit { void on(File f); }

    static void runFind(MainActivity a, String msg, Find f, Got g) {
        Dialog d = UI.progress(a, msg); d.show();
        new Thread(() -> { List<File> r; try { r = f.run(); } catch (Exception e) { r = new ArrayList<>(); }
            final List<File> fr = new ArrayList<>(r); a.runOnUiThread(() -> { d.dismiss(); g.on(fr); }); }).start();
    }
    static void work(MainActivity a, String msg, Work w, Runnable done) {
        Dialog d = UI.progress(a, msg); d.show();
        new Thread(() -> { String e; try { e = w.run(); } catch (Exception ex) { e = ex.getMessage(); }
            final String fe = e; a.runOnUiThread(() -> { d.dismiss(); if (fe != null) UI.toast(a, fe); else if (done != null) done.run(); a.refreshAll(); }); }).start();
    }
    static void walk(File root, Visit v) {
        ArrayDeque<File> st = new ArrayDeque<>(); st.push(root); int guard = 0;
        while (!st.isEmpty() && guard++ < 200000) { File d = st.pop(); File[] ls = d.listFiles(); if (ls == null) continue;
            for (File f : ls) { if (f.getName().startsWith(".")) continue; if (f.isDirectory()) st.push(f); else v.on(f); } }
    }
    static ScrollView scroll(MainActivity a, View v) { ScrollView s = new ScrollView(a); s.addView(v); return s; }

    public static long dirSize(File f) {
        if (f == null || !f.exists()) return 0; if (f.isFile()) return f.length();
        long s = 0; File[] ls = f.listFiles(); if (ls != null) for (File c : ls) s += dirSize(c); return s;
    }
    public static void deleteTree(File f) { if (f.isDirectory()) { File[] ls = f.listFiles(); if (ls != null) for (File c : ls) deleteTree(c); } f.delete(); }
    public static void copyTree(File s, File t) throws IOException {
        if (s.isDirectory()) { t.mkdirs(); File[] ls = s.listFiles(); if (ls != null) for (File c : ls) copyTree(c, new File(t, c.getName())); }
        else Cloud.copy(s, t);
    }
    public static void find(File d, String q, List<File> out, int max) {
        File[] ls = d.listFiles(); if (ls == null) return;
        for (File f : ls) { if (out.size() >= max) return; if (f.getName().toLowerCase().contains(q)) out.add(f); if (f.isDirectory() && !f.getName().startsWith(".")) find(f, q, out, max); }
    }
    public static void zip(List<File> fs, File out) throws IOException {
        try (ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(out)))) {
            for (File f : fs) addZip(z, f, f.getName());
        }
    }
    static void addZip(ZipOutputStream z, File f, String name) throws IOException {
        if (f.isDirectory()) { File[] ls = f.listFiles(); if (ls == null || ls.length == 0) { z.putNextEntry(new ZipEntry(name + "/")); z.closeEntry(); return; }
            for (File c : ls) addZip(z, c, name + "/" + c.getName()); return; }
        z.putNextEntry(new ZipEntry(name));
        try (InputStream in = new FileInputStream(f)) { byte[] b = new byte[1 << 16]; int n; while ((n = in.read(b)) > 0) z.write(b, 0, n); }
        z.closeEntry();
    }
    public static void unzip(File zip, File dir) throws IOException {
        dir.mkdirs(); String root = dir.getCanonicalPath();
        try (ZipInputStream z = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip)))) {
            ZipEntry e; byte[] b = new byte[1 << 16];
            while ((e = z.getNextEntry()) != null) {
                File o = new File(dir, e.getName());
                if (!o.getCanonicalPath().startsWith(root)) continue; // zip-slip guard
                if (e.isDirectory()) { o.mkdirs(); continue; }
                o.getParentFile().mkdirs();
                try (OutputStream os = new FileOutputStream(o)) { int n; while ((n = z.read(b)) > 0) os.write(b, 0, n); }
            }
        }
    }
}
