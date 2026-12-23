package com.sojib.meghghor;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.File;
import java.util.*;

/** Phone file manager: browse, open, share, rename, copy, move, zip/unzip, delete, send to cloud. */
public class FilesTab extends MainActivity.Tab {
    File dir; int sort = 0; final ArrayList<File> items = new ArrayList<>(); final LinkedHashSet<File> sel = new LinkedHashSet<>();
    ListView lv; BaseAdapter ad; LinearLayout crumbs, permCard, pasteBar, catRow; TextView empty, pasteTxt, selCount; View selBar;
    static List<File> clip = new ArrayList<>(); static boolean clipMove;

    FilesTab(MainActivity a) { super(a); dir = Worker.root(); }

    @Override View build() {
        LinearLayout l = UI.col(a);
        l.setPadding(UI.dp(a, 18), UI.dp(a, 22), UI.dp(a, 18), 0);
        LinearLayout top = UI.row(a);
        top.addView(UI.title(a, L.t("ফোন"), 30), UI.lp(0, UI.WC, 1));
        View srch = UI.darkBtn(a, "search", L.t("খুঁজুন")); srch.setOnClickListener(v -> UI.prompt(a, L.t("ফাইল খুঁজুন"), L.t("নামের অংশ লিখুন"), "", false, this::search));
        View sortB = UI.darkBtn(a, "sort", L.t("সাজান")); sortB.setOnClickListener(v ->
                UI.menu(a, L.t("সাজান"), new String[]{"sort", "refresh", "pie"}, new String[]{L.t("নাম"), L.t("নতুন আগে"), L.t("বড় আগে")}, i -> { sort = i; refresh(); }));
        View add = UI.darkBtn(a, "plus", L.t("নতুন ফোল্ডার")); add.setOnClickListener(v -> UI.prompt(a, L.t("নতুন ফোল্ডার"), L.t("নাম"), "", false, s -> {
            if (!s.isEmpty() && new File(dir, s).mkdirs()) refresh(); else UI.toast(a, L.t("তৈরি করা যায়নি")); }));
        top.addView(srch); top.addView(sortB, UI.lpm(a, UI.WC, UI.WC, 8, 0, 8, 0)); top.addView(add);
        l.addView(top);

        // quick categories
        HorizontalScrollView cs = new HorizontalScrollView(a); cs.setHorizontalScrollBarEnabled(false);
        catRow = UI.row(a); cs.addView(catRow);
        String[][] cats = {{"phone", L.t("ফোন"), ""}, {"download", L.t("ডাউনলোড"), "Download"}, {"image", "DCIM", "DCIM"}, {"doc", L.t("ডকুমেন্ট"), "Documents"},
                {"music", L.t("মিউজিক"), "Music"}, {"video", L.t("মুভি"), "Movies"}, {"telegram", "WhatsApp", "Android/media/com.whatsapp/WhatsApp/Media"}};
        for (String[] c : cats) {
            LinearLayout ch = UI.row(a); ch.setPadding(UI.dp(a, 10), UI.dp(a, 6), UI.dp(a, 14), UI.dp(a, 6));
            ch.setBackground(UI.ripple(UI.round(Th.surface, UI.dp(a, 20)), UI.dp(a, 20)));
            ch.addView(new UI.IconView(a, c[0], Th.ink).scale(0.55f), UI.lp(UI.dp(a, 22), UI.dp(a, 22)));
            ch.addView(UI.text(a, c[1], 13, Th.ink, Th.bold), UI.lpm(a, UI.WC, UI.WC, 6, 0, 0, 0));
            ch.setOnClickListener(v -> { File d = c[2].isEmpty() ? Worker.root() : new File(Worker.root(), c[2]); if (d.isDirectory()) { dir = d; sel.clear(); refresh(); } else UI.toast(a, L.t("ফোল্ডারটি নেই")); });
            catRow.addView(ch, UI.lpm(a, UI.WC, UI.WC, 0, 0, 8, 0));
        }
        l.addView(cs, UI.lpm(a, UI.MP, UI.WC, 0, 10, 0, 8));

        HorizontalScrollView crs = new HorizontalScrollView(a); crs.setHorizontalScrollBarEnabled(false);
        crumbs = UI.row(a); crs.addView(crumbs);
        l.addView(crs, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 6));

        permCard = UI.card(a);
        permCard.addView(UI.title(a, L.t("সব ফাইলের অনুমতি দরকার"), 16));
        permCard.addView(UI.text(a, L.t("ফাইল ম্যানেজার, WhatsApp ফোল্ডার ব্যাকআপ ও ক্লিনারের জন্য \"All files access\" চালু করুন।"), 13, Th.sub, null));
        LinearLayout pb = UI.btn(a, "check", L.t("চালু করুন"), 0); pb.setOnClickListener(v -> a.askAllFiles());
        permCard.addView(pb, UI.lpm(a, UI.WC, UI.WC, 0, 12, 0, 0));
        l.addView(permCard, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 10));

        pasteBar = UI.row(a);
        pasteBar.setBackground(UI.round(Th.alpha(Th.a1, 0.1f), UI.dp(a, 16), UI.dp(a, 1), Th.alpha(Th.a1, 0.3f)));
        pasteBar.setPadding(UI.dp(a, 14), UI.dp(a, 4), UI.dp(a, 4), UI.dp(a, 4));
        pasteTxt = UI.text(a, "", 13.5f, Th.ink, Th.bold); pasteBar.addView(pasteTxt, UI.lp(0, UI.WC, 1));
        LinearLayout pst = UI.btn(a, "check", L.t("এখানে রাখুন"), 0); pst.setOnClickListener(v -> paste()); pasteBar.addView(pst);
        View pc = UI.iconBtn(a, "close", L.t("বাতিল"), Th.sub); pc.setOnClickListener(v -> { clip.clear(); refresh(); }); pasteBar.addView(pc);
        l.addView(pasteBar, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 8));

        FrameLayout fr = new FrameLayout(a);
        lv = new ListView(a); lv.setDivider(null); lv.setDividerHeight(UI.dp(a, 10)); lv.setSelector(new android.graphics.drawable.ColorDrawable(0));
        lv.setPadding(0, 0, 0, UI.dp(a, 110)); lv.setClipToPadding(false);
        ad = new BaseAdapter() {
            public int getCount() { return items.size(); }
            public Object getItem(int i) { return items.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup p) { return row(items.get(i)); }
        };
        lv.setAdapter(ad);
        lv.setOnItemClickListener((p, v, pos, id) -> tap(items.get(pos)));
        lv.setOnItemLongClickListener((p, v, pos, id) -> { menu(items.get(pos)); return true; });
        fr.addView(lv, new FrameLayout.LayoutParams(-1, -1));
        empty = UI.text(a, L.t("ফোল্ডারটি খালি"), 14.5f, Th.sub, null); empty.setGravity(Gravity.CENTER);
        fr.addView(empty, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        LinearLayout sb = UI.row(a);
        sb.setBackground(UI.round(Th.ink, UI.dp(a, 22)));
        sb.setPadding(UI.dp(a, 14), UI.dp(a, 6), UI.dp(a, 6), UI.dp(a, 6));
        selCount = UI.text(a, "", 14.5f, Th.surface, Th.bold); sb.addView(selCount, UI.lp(0, UI.WC, 1));
        String[][] acts = {{"cloudup", L.t("ক্লাউডে")}, {"copy", L.t("কপি")}, {"move", L.t("সরান")}, {"zip", L.t("জিপ")}, {"share", L.t("শেয়ার")}, {"trash", L.t("মুছুন")}, {"close", L.t("বাতিল")}};
        for (String[] ac : acts) { View b = UI.iconBtn(a, ac[0], ac[1], Th.surface); b.setOnClickListener(v -> selAction(ac[0], new ArrayList<>(sel))); sb.addView(b); }
        selBar = sb; sb.setVisibility(View.GONE);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); sp.bottomMargin = UI.dp(a, 88);
        fr.addView(sb, sp);
        l.addView(fr, UI.lp(UI.MP, 0, 1));
        return l;
    }

    public void open(String rel) { if (lv == null) get(); File d = new File(Worker.root(), rel); if (d.isDirectory()) { dir = d; sel.clear(); refresh(); } }

    @Override void refresh() {
        if (lv == null) return;
        boolean ok = a.hasAllFiles();
        permCard.setVisibility(ok ? View.GONE : View.VISIBLE);
        final File d = dir; final int gen = ++listGen; final boolean hidden = new Prefs(a).showHidden(); final int so = sort;
        paintCrumbs();
        // list and stat files off the main thread: big folders (DCIM, WhatsApp) no longer freeze scrolling
        new Thread(() -> {
            File[] ls = d.listFiles();
            List<File> out = new ArrayList<>(); HashMap<File, long[]> meta = new HashMap<>();
            if (ls != null) for (File f : ls) if (hidden || !f.getName().startsWith(".")) {
                boolean isDir = f.isDirectory(); long sz;
                if (isDir) { String[] c = f.list(); sz = c == null ? 0 : c.length; } else sz = f.length();
                meta.put(f, new long[]{isDir ? 1 : 0, sz, f.lastModified()}); out.add(f);
            }
            Collections.sort(out, (x, y) -> {
                long[] mx = meta.get(x), my = meta.get(y);
                if (mx[0] != my[0]) return mx[0] == 1 ? -1 : 1;
                if (so == 1) return Long.compare(my[2], mx[2]);
                if (so == 2) return Long.compare(my[1], mx[1]);
                return x.getName().compareToIgnoreCase(y.getName());
            });
            a.runOnUiThread(() -> {
                if (gen != listGen) return;
                items.clear(); items.addAll(out); attrs.clear(); attrs.putAll(meta);
                ad.notifyDataSetChanged();
                empty.setVisibility(items.isEmpty() && ok ? View.VISIBLE : View.GONE);
            });
        }).start();
        pasteBar.setVisibility(clip.isEmpty() ? View.GONE : View.VISIBLE);
        pasteTxt.setText(UI.bn(clip.size()) + L.t("টি ") + (clipMove ? L.t("সরানোর") : L.t("কপির")) + L.t(" জন্য প্রস্তুত"));
        selBar.setVisibility(sel.isEmpty() ? View.GONE : View.VISIBLE);
        selCount.setText(UI.bn(sel.size()) + L.t("টি"));
    }

    void paintCrumbs() {
        crumbs.removeAllViews();
        String rootP = Worker.root().getAbsolutePath();
        List<File> chain = new ArrayList<>();
        for (File f = dir; f != null && f.getAbsolutePath().startsWith(rootP); f = f.getParentFile()) chain.add(0, f);
        for (int i = 0; i < chain.size(); i++) {
            File f = chain.get(i);
            TextView t = UI.text(a, i == 0 ? L.t("📱 ফোন") : f.getName(), 13.5f, i == chain.size() - 1 ? Th.ink : Th.sub, Th.bold);
            t.setPadding(UI.dp(a, 4), UI.dp(a, 4), UI.dp(a, 4), UI.dp(a, 4));
            t.setOnClickListener(v -> { dir = f; refresh(); });
            crumbs.addView(t);
            if (i < chain.size() - 1) crumbs.addView(UI.text(a, "›", 15, Th.sub, null));
        }
    }

    int listGen; final HashMap<File, long[]> attrs = new HashMap<>();
    long[] attr(File f) { long[] m = attrs.get(f); if (m == null) { boolean dd = f.isDirectory(); m = new long[]{dd ? 1 : 0, dd ? 0 : f.length(), f.lastModified()}; } return m; }

    View row(File f) {
        long[] at = attr(f); boolean isDir = at[0] == 1;
        LinearLayout r = UI.row(a);
        r.setPadding(UI.dp(a, 12), UI.dp(a, 12), UI.dp(a, 6), UI.dp(a, 12));
        r.setBackground(sel.contains(f) ? UI.round(Th.surface, UI.dp(a, 24), UI.dp(a, 2), Th.ink) : UI.round(Th.surface, UI.dp(a, 24)));
        FrameLayout pic = new FrameLayout(a);
        String ic = isDir ? "folder" : Icons.forFile(f.getName(), null);
        pic.addView(UI.badge(a, ic, isDir ? Th.ink : Icons.colorFor(ic), 48));
        if (ic.equals("image") || ic.equals("video")) { ImageView im = new ImageView(a); im.setScaleType(ImageView.ScaleType.CENTER_CROP);
            im.setBackground(UI.round(0, UI.dp(a, 12))); im.setClipToOutline(true); pic.addView(im, new FrameLayout.LayoutParams(UI.dp(a, 44), UI.dp(a, 44))); Thumbs.file(im, f); }
        r.addView(pic, UI.lp(UI.dp(a, 48), UI.dp(a, 48)));
        LinearLayout tc = UI.col(a);
        TextView t = UI.text(a, f.getName(), 14.5f, Th.ink, Th.bold); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.MIDDLE); tc.addView(t);
        String sub;
        sub = isDir ? UI.bn(at[1]) + L.t("টি আইটেম") : UI.size(at[1]);
        tc.addView(UI.text(a, sub + " · " + UI.date(at[2]), 12, Th.sub, null));
        r.addView(tc, UI.lpm(a, 0, UI.WC, 12, 0, 0, 0)); ((LinearLayout.LayoutParams) tc.getLayoutParams()).weight = 1;
        View more = UI.iconBtn(a, "more", L.t("আরো"), Th.sub); more.setOnClickListener(v -> menu(f)); more.setFocusable(false);
        r.addView(more);
        return r;
    }

    void tap(File f) {
        if (!sel.isEmpty()) { if (!sel.remove(f)) sel.add(f); ad.notifyDataSetChanged(); refresh(); return; }
        if (f.isDirectory()) { dir = f; refresh(); lv.setSelection(0); }
        else if (f.getName().toLowerCase().endsWith(".zip")) UI.menu(a, f.getName(), new String[]{"zip", "eye"}, new String[]{L.t("এখানে আনজিপ করুন"), L.t("অন্য অ্যাপে খুলুন")}, i -> { if (i == 0) unzip(f); else a.openLocal(f); });
        else a.openLocal(f);
    }

    @Override boolean back() {
        if (!sel.isEmpty()) { sel.clear(); refresh(); return true; }
        File p = dir.getParentFile();
        if (p != null && !dir.getAbsolutePath().equals(Worker.root().getAbsolutePath())) { dir = p; refresh(); return true; }
        return false;
    }

    void menu(File f) {
        boolean zip = f.getName().toLowerCase().endsWith(".zip");
        List<String> ic = new ArrayList<>(Arrays.asList("select", "cloudup", "share", "edit", "copy", "move", zip ? "zip" : "zip", "info", "trash"));
        List<String> lb = new ArrayList<>(Arrays.asList(L.t("নির্বাচন করুন"), f.isDirectory() ? L.t("পুরো ফোল্ডার ক্লাউডে আপলোড") : L.t("ক্লাউডে আপলোড"), L.t("শেয়ার"), L.t("নাম বদলান"), L.t("কপি"), L.t("সরান"), zip ? L.t("আনজিপ") : L.t("জিপ বানান"), L.t("তথ্য"), L.t("মুছে ফেলুন")));
        if (f.isDirectory()) { ic.add(1, "shield"); lb.add(1, new Prefs(a).backupDirs().contains(f.getAbsolutePath()) ? L.t("অটো ব্যাকআপ থেকে বাদ দিন") : L.t("অটো ব্যাকআপে যোগ করুন")); }
        UI.menu(a, f.getName(), ic.toArray(new String[0]), lb.toArray(new String[0]), i -> {
            String act = ic.get(i);
            List<File> one = Collections.singletonList(f);
            switch (act) {
                case "select": sel.add(f); refresh(); break;
                case "shield": { Prefs p = new Prefs(a); Set<String> d = p.backupDirs(); if (!d.remove(f.getAbsolutePath())) d.add(f.getAbsolutePath()); p.backupDirs(d);
                    if (!p.autoBackup() && !d.isEmpty()) { p.put("auto", true); Worker.schedule(a); } UI.toast(a, L.t("অটো ব্যাকআপ হালনাগাদ হয়েছে")); break; }
                case "edit": UI.prompt(a, L.t("নতুন নাম"), L.t("নাম"), f.getName(), false, s -> { if (!s.isEmpty() && f.renameTo(new File(f.getParentFile(), s))) refresh(); else UI.toast(a, L.t("নাম বদলানো যায়নি")); }); break;
                case "zip": if (zip) unzip(f); else selAction("zip", one); break;
                case "info": UI.confirm(a, f.getName(), L.t("পথ: ") + f.getAbsolutePath() + L.t("\nআকার: ") + UI.size(f.isDirectory() ? Tools.dirSize(f) : f.length()) + L.t("\nপরিবর্তন: ") + UI.date(f.lastModified()), L.t("ঠিক আছে"), false, () -> {}); break;
                default: selAction(act, one);
            }
        });
    }

    void selAction(String act, List<File> fs) {
        switch (act) {
            case "close": sel.clear(); refresh(); break;
            case "cloudup": {
                Db db = Db.get(a); int n = 0;
                for (File f : fs) n += enqueueTree(db, f, f.isDirectory() ? "/" + f.getName() : "/");
                Worker.kick(a); UI.toast(a, UI.bn(n) + L.t("টি ফাইল আপলোড তালিকায়")); sel.clear(); refresh(); break;
            }
            case "share": { List<File> files = new ArrayList<>(); for (File f : fs) if (f.isFile()) files.add(f); if (!files.isEmpty()) a.shareLocal(files); break; }
            case "copy": case "move": clip = new ArrayList<>(fs); clipMove = act.equals("move"); sel.clear(); refresh(); UI.toast(a, L.t("যেখানে রাখবেন সেই ফোল্ডারে গিয়ে \"এখানে রাখুন\" চাপুন")); break;
            case "zip": UI.prompt(a, L.t("জিপের নাম"), L.t("নাম"), (fs.size() == 1 ? fs.get(0).getName() : "archive") + ".zip", false, s -> {
                if (s.isEmpty()) return; File out = Cloud.unique(dir, s.endsWith(".zip") ? s : s + ".zip");
                run(L.t("জিপ হচ্ছে…"), () -> { Tools.zip(fs, out); return null; }); sel.clear(); }); break;
            case "trash": UI.confirm(a, UI.bn(fs.size()) + L.t("টি আইটেম মুছবেন?"), L.t("এটি ফোন থেকে স্থায়ীভাবে মুছে যাবে।"), L.t("মুছুন"), true, () -> {
                run(L.t("মুছছে…"), () -> { for (File f : fs) Tools.deleteTree(f); return null; }); sel.clear(); }); break;
        }
    }

    int enqueueTree(Db db, File f, String folder) {
        if (f.isFile()) { if (db.queued(f.getAbsolutePath())) return 0; db.enqueue(0, f.getAbsolutePath(), folder, f.getName(), f.length(), false, 0); return 1; }
        int n = 0; File[] ls = f.listFiles(); if (ls == null) return 0;
        for (File c : ls) if (!c.getName().startsWith(".")) n += enqueueTree(db, c, c.isDirectory() ? folder + "/" + c.getName() : folder);
        return n;
    }

    void paste() {
        List<File> src = new ArrayList<>(clip); boolean mv = clipMove; File dest = dir;
        for (File s : src) if (dest.getAbsolutePath().startsWith(s.getAbsolutePath() + "/") || dest.equals(s)) { UI.toast(a, L.t("ফোল্ডারকে নিজের ভিতরে রাখা যায় না")); return; }
        clip.clear();
        run(mv ? L.t("সরানো হচ্ছে…") : L.t("কপি হচ্ছে…"), () -> {
            for (File s : src) {
                File t = Cloud.unique(dest, s.getName());
                if (mv && s.renameTo(t)) continue;
                Tools.copyTree(s, t);
                if (mv) Tools.deleteTree(s);
            }
            return null;
        });
    }

    void unzip(File f) {
        String base = f.getName().replaceAll("(?i)\\.zip$", "");
        File out = Cloud.unique(f.getParentFile(), base);
        run(L.t("আনজিপ হচ্ছে…"), () -> { Tools.unzip(f, out); return null; });
    }

    void search(String q) {
        if (q.isEmpty()) return;
        File start = dir;
        run(L.t("খুঁজছে…"), () -> {
            List<File> res = new ArrayList<>(); Tools.find(start, q.toLowerCase(), res, 300);
            a.runOnUiThread(() -> Tools.fileList(a, "\"" + q + "\" — " + UI.bn(res.size()) + L.t("টি"), res, false));
            return null;
        });
    }

    interface Job { String run() throws Exception; }
    void run(String msg, Job j) {
        android.app.Dialog d = UI.progress(a, msg); d.show();
        new Thread(() -> { String e; try { e = j.run(); } catch (Exception ex) { e = ex.getMessage(); }
            final String fe = e; a.runOnUiThread(() -> { d.dismiss(); if (fe != null) UI.toast(a, fe); refresh(); }); }).start();
    }
}
