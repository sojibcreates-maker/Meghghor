package com.sojib.meghghor;

import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.File;
import java.util.*;

/** Cloud drive: folders with colours, files, search, filters, star, rename, move, download, share, delete. */
public class CloudTab extends MainActivity.Tab {
    String path = "/"; int filter = 0; String query = ""; int sort = 0;
    LinearLayout crumbs, filterRow; GridView grid; TextView empty; EditText search; View selBar; TextView selCount;
    final ArrayList<Object> items = new ArrayList<>();
    final HashSet<Long> sel = new HashSet<>();
    Adapter ad; boolean gridMode = true;
    final HashMap<String, long[]> fInfo = new HashMap<>();
    long[] info(String p) { long[] v = fInfo.get(p); if (v == null) { Db db = Db.get(a); v = new long[]{db.folderStats(p)[0], db.folderColor(p)}; fInfo.put(p, v); } return v; }
    static final String[] FILTERS = {L.t("সব"), L.t("স্টার"), L.t("ছবি"), L.t("ভিডিও"), L.t("ডকুমেন্ট"), L.t("অডিও"), L.t("লক করা")};

    CloudTab(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout l = UI.col(a);
        l.setPadding(UI.dp(a, 18), UI.dp(a, 22), UI.dp(a, 18), 0);
        LinearLayout top = UI.row(a);
        top.addView(UI.title(a, L.t("ক্লাউড"), 30), UI.lp(0, UI.WC, 1));
        int ic = Th.onAccent;
        View sortB = UI.darkBtn(a, "sort", L.t("সাজান")); sortB.setOnClickListener(v -> sortMenu());
        View view = UI.darkBtn(a, new Prefs(a).grid() ? "list" : "grid", L.t("ভিউ"));
        view.setOnClickListener(v -> { Prefs p = new Prefs(a); p.put("grid", !p.grid()); ((UI.IconView) v).set(p.grid() ? "list" : "grid", ic); gridMode = p.grid(); applyCols(); ad.notifyDataSetChanged(); });
        View add = UI.darkBtn(a, "plus", L.t("নতুন")); add.setOnClickListener(v -> addMenu());
        top.addView(sortB); top.addView(view, UI.lpm(a, UI.WC, UI.WC, 8, 0, 8, 0)); top.addView(add);
        l.addView(top);

        search = UI.input(a, L.t("ক্লাউডে খুঁজুন…"), android.text.InputType.TYPE_CLASS_TEXT);
        search.setBackground(UI.round(Th.surface, UI.dp(a, 28))); search.setMinHeight(UI.dp(a, 54)); search.setPadding(UI.dp(a, 20), 0, UI.dp(a, 20), 0);
        search.setCompoundDrawablePadding(UI.dp(a, 8));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a1, int b, int c) {}
            public void onTextChanged(CharSequence s, int a1, int b, int c) {}
            public void afterTextChanged(Editable e) { query = e.toString().trim(); refresh(); }
        });
        l.addView(search, UI.lpm(a, UI.MP, UI.WC, 0, 16, 0, 12));

        HorizontalScrollView fs = new HorizontalScrollView(a); fs.setHorizontalScrollBarEnabled(false);
        filterRow = UI.row(a); fs.addView(filterRow);
        l.addView(fs, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 8));
        paintFilters();

        HorizontalScrollView cs = new HorizontalScrollView(a); cs.setHorizontalScrollBarEnabled(false);
        crumbs = UI.row(a); cs.addView(crumbs);
        l.addView(cs, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 6));

        FrameLayout fr = new FrameLayout(a);
        grid = new GridView(a);
        grid.setVerticalSpacing(UI.dp(a, 10)); grid.setHorizontalSpacing(UI.dp(a, 10));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH); grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
        grid.setPadding(0, UI.dp(a, 4), 0, UI.dp(a, 110)); grid.setClipToPadding(false);
        ad = new Adapter(); grid.setAdapter(ad); applyCols();
        grid.setOnItemClickListener((p, v, pos, id) -> tap(items.get(pos)));
        grid.setOnItemLongClickListener((p, v, pos, id) -> { longTap(items.get(pos)); return true; });
        fr.addView(grid, new FrameLayout.LayoutParams(-1, -1));
        empty = UI.text(a, "", 14.5f, Th.sub, null); empty.setGravity(Gravity.CENTER);
        fr.addView(empty, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        // selection bar
        LinearLayout sb = UI.row(a);
        sb.setBackground(UI.round(Th.ink, UI.dp(a, 22)));
        sb.setPadding(UI.dp(a, 14), UI.dp(a, 6), UI.dp(a, 6), UI.dp(a, 6));
        selCount = UI.text(a, "", 14.5f, Th.surface, Th.bold); sb.addView(selCount, UI.lp(0, UI.WC, 1));
        String[][] acts = {{"download", L.t("ডাউনলোড")}, {"move", L.t("সরান")}, {"starf", L.t("স্টার")}, {"trash", L.t("মুছুন")}, {"close", L.t("বাতিল")}};
        for (String[] ac : acts) { View b = UI.iconBtn(a, ac[0], ac[1], Th.surface); b.setOnClickListener(v -> selAction(ac[0])); sb.addView(b); }
        selBar = sb; sb.setVisibility(View.GONE);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); sp.bottomMargin = UI.dp(a, 88);
        fr.addView(sb, sp);
        l.addView(fr, UI.lp(UI.MP, 0, 1));
        return l;
    }

    public void focusSearch() { if (search == null) get(); search.requestFocus();
        ((android.view.inputmethod.InputMethodManager) a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).showSoftInput(search, 0); }
    public void showFilter(int f) { if (grid == null) get(); filter = f; paintFilters(); refresh(); }
    public void open(String p) { if (grid == null) get(); filter = 0; query = ""; search.setText(""); path = p; paintFilters(); refresh(); }
    public void searchFor(String q) { if (grid == null) get(); filter = 0; paintFilters(); search.setText(q); search.setSelection(q.length()); }
    public void newFolder() { if (grid == null) get();
        UI.prompt(a, L.t("নতুন ফোল্ডার"), L.t("ফোল্ডারের নাম"), "", false, s -> { if (s.isEmpty() || s.contains("/")) return;
            Db.get(a).putFolder((path.equals("/") ? "" : path) + "/" + s, 0); refresh(); }); }

    void applyCols() { grid.setNumColumns(new Prefs(a).grid() ? 3 : 1); }

    void paintFilters() {
        filterRow.removeAllViews();
        for (int i = 0; i < FILTERS.length; i++) {
            final int idx = i;
            TextView c = UI.chip(a, FILTERS[i], i == filter);
            c.setOnClickListener(v -> { filter = idx; paintFilters(); refresh(); });
            filterRow.addView(c, UI.lpm(a, UI.WC, UI.WC, 0, 0, 8, 0));
        }
    }

    void paintCrumbs() {
        crumbs.removeAllViews();
        boolean flat = filter != 0 || !query.isEmpty();
        List<String> parts = new ArrayList<>(); parts.add("/");
        if (!flat) { String acc = ""; for (String s : path.split("/")) if (!s.isEmpty()) { acc += "/" + s; parts.add(acc); } }
        for (int i = 0; i < parts.size(); i++) {
            final String p = parts.get(i);
            String label = p.equals("/") ? L.t("☁ আমার ক্লাউড") : L.folder(p.substring(p.lastIndexOf('/') + 1));
            TextView t = UI.text(a, label, 13.5f, i == parts.size() - 1 ? Th.ink : Th.sub, Th.bold);
            t.setPadding(UI.dp(a, 4), UI.dp(a, 4), UI.dp(a, 4), UI.dp(a, 4));
            t.setOnClickListener(v -> { path = p; refresh(); });
            crumbs.addView(t);
            if (i < parts.size() - 1) crumbs.addView(UI.text(a, "›", 15, Th.sub, null));
        }
        if (flat) crumbs.addView(UI.text(a, "  ·  " + (query.isEmpty() ? FILTERS[filter] : "\"" + query + "\""), 13.5f, Th.a1, Th.bold));
    }

    @Override void refresh() {
        if (grid == null) return;
        Db db = Db.get(a);
        items.clear();
        boolean flat = filter != 0 || !query.isEmpty();
        String order = sort == 0 ? "date DESC" : sort == 1 ? "name COLLATE NOCASE" : "size DESC";
        if (!flat) {
            items.addAll(db.subFolders(path));
            items.addAll(db.files("folder=?", new String[]{path}, order));
        } else {
            StringBuilder w = new StringBuilder("folder NOT LIKE '/.trash%'"); ArrayList<String> args = new ArrayList<>();
            if (!query.isEmpty()) { w.append(" AND name LIKE ?"); args.add("%" + query + "%"); }
            switch (filter) {
                case 1: w.append(" AND star=1"); break;
                case 2: w.append(" AND (mime LIKE 'image%')"); break;
                case 3: w.append(" AND (mime LIKE 'video%')"); break;
                case 4: w.append(" AND (mime LIKE 'application/pdf' OR mime LIKE '%document%' OR mime LIKE 'text%' OR mime LIKE '%sheet%' OR mime LIKE '%presentation%' OR mime LIKE '%msword%')"); break;
                case 5: w.append(" AND (mime LIKE 'audio%')"); break;
                case 6: w.append(" AND enc=1"); break;
            }
            items.addAll(db.files(w.toString(), args.toArray(new String[0]), order));
        }
        // folder counts and colours once per refresh, not on every scroll
        fInfo.clear();
        for (Object o : items) if (o instanceof String) { String fp = (String) o; fInfo.put(fp, new long[]{db.folderStats(fp)[0], db.folderColor(fp)}); }
        gridMode = new Prefs(a).grid();
        ad.notifyDataSetChanged();
        paintCrumbs();
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(db.cloudStats()[0] == 0 ? L.t("এখনো কোনো ফাইল নেই।\n＋ চেপে আপলোড করুন, বা হোম থেকে ব্যাকআপ চালু করুন।") : L.t("এখানে কিছু নেই"));
        paintSel();
    }

    @Override boolean back() {
        if (!sel.isEmpty()) { sel.clear(); refresh(); return true; }
        if (!query.isEmpty()) { search.setText(""); return true; }
        if (filter != 0) { filter = 0; paintFilters(); refresh(); return true; }
        if (!path.equals("/")) { int i = path.lastIndexOf('/'); path = i <= 0 ? "/" : path.substring(0, i); refresh(); return true; }
        return false;
    }

    // ------------------------------------------------------------------ actions
    void tap(Object o) {
        if (o instanceof String) { if (!sel.isEmpty()) return; path = (String) o; refresh(); return; }
        Db.F f = (Db.F) o;
        if (!sel.isEmpty()) { if (!sel.remove(f.id)) sel.add(f.id); ad.notifyDataSetChanged(); paintSel(); return; }
        a.fetchThen(f, a::openLocal);
    }

    void longTap(Object o) {
        if (o instanceof String) { folderMenu((String) o); return; }
        Db.F f = (Db.F) o;
        String[] ic = {"select", "eye", "download", "share", f.star ? "star" : "starf", "edit", "move", "info", "trash"};
        String[] lb = {L.t("নির্বাচন করুন"), L.t("খুলুন"), L.t("ফোনে সেভ (Download)"), L.t("শেয়ার"), f.star ? L.t("স্টার সরান") : L.t("স্টার দিন"), L.t("নাম বদলান"), L.t("অন্য ফোল্ডারে সরান"), L.t("তথ্য"), L.t("রিসাইকেল বিনে সরান")};
        UI.menu(a, f.name, ic, lb, i -> {
            switch (i) {
                case 0: sel.add(f.id); ad.notifyDataSetChanged(); paintSel(); break;
                case 1: a.fetchThen(f, a::openLocal); break;
                case 2: Db.get(a).enqueue(1, null, null, f.name, f.size, false, f.id); Worker.kick(a); UI.toast(a, L.t("ডাউনলোড শুরু হয়েছে, Download/Meghghor-এ সেভ হবে")); break;
                case 3: a.fetchThen(f, file -> a.shareLocal(Collections.singletonList(file))); break;
                case 4: f.star = !f.star; bg(() -> Cloud.saveMeta(a, f)); break;
                case 5: UI.prompt(a, L.t("নতুন নাম"), L.t("নাম"), f.name, false, s -> { if (s.isEmpty()) return; f.name = s; bg(() -> Cloud.saveMeta(a, f)); }); break;
                case 6: Tools.pickCloudFolder(a, path, dest -> { f.folder = dest; bg(() -> Cloud.saveMeta(a, f)); }); break;
                case 7: info(f); break;
                case 8: bg(() -> Cloud.trash(a, Collections.singletonList(f))); UI.toast(a, L.t("রিসাইকেল বিনে সরানো হয়েছে")); break;
            }
        });
    }

    void info(Db.F f) {
        String s = L.t("ফোল্ডার: ") + f.folder + L.t("\nআকার: ") + UI.size(f.size) + L.t("\nআপলোড: ") + UI.date(f.date) + L.t("\nধরন: ") + (f.mime == null ? "-" : f.mime)
                + L.t("\nভাগ: ") + UI.bn(f.parts) + (f.enc ? L.t("\nএনক্রিপশন: AES-256 🔒") : "") + (f.local != null && !f.local.isEmpty() ? L.t("\nফোনের পথ: ") + f.local : "");
        UI.confirm(a, f.name, s, L.t("ঠিক আছে"), false, () -> {});
    }

    void folderMenu(String p) {
        String name = p.substring(p.lastIndexOf('/') + 1);
        UI.menu(a, name, new String[]{"folder", "palette", "edit", "download", "trash"},
                new String[]{L.t("খুলুন"), L.t("রং বদলান"), L.t("নাম বদলান"), L.t("সব ফাইল ডাউনলোড"), L.t("ফোল্ডার মুছুন")}, i -> {
            Db db = Db.get(a);
            List<Db.F> inside = db.files("folder=? OR folder LIKE ?", new String[]{p, p + "/%"}, null);
            switch (i) {
                case 0: path = p; refresh(); break;
                case 1: colorPick(p); break;
                case 2: UI.prompt(a, L.t("ফোল্ডারের নতুন নাম"), L.t("নাম"), name, false, s -> {
                    if (s.isEmpty() || s.contains("/")) return;
                    String np = p.substring(0, p.lastIndexOf('/') + 1) + s; if (np.startsWith("//")) np = np.substring(1);
                    final String fnp = np; int col = db.folderColor(p);
                    bg(() -> { for (Db.F f : inside) { f.folder = fnp + f.folder.substring(p.length()); String e = Cloud.saveMeta(a, f); if (e != null) return e; }
                        db.deleteFolder(p); db.putFolder(fnp, col); return null; });
                }); break;
                case 3: for (Db.F f : inside) db.enqueue(1, null, null, f.name, f.size, false, f.id); Worker.kick(a); UI.toast(a, UI.bn(inside.size()) + L.t("টি ফাইল ডাউনলোড হবে")); break;
                case 4: UI.confirm(a, "\"" + name + L.t("\" মুছবেন?"), L.t("ভিতরের ") + UI.bn(inside.size()) + L.t("টি ফাইল রিসাইকেল বিনে যাবে।"), L.t("মুছুন"), true,
                        () -> bg(() -> { String e = Cloud.trash(a, inside); if (e == null) db.deleteFolder(p); return e; })); break;
            }
        });
    }

    void colorPick(String p) {
        LinearLayout l = UI.col(a);
        l.addView(UI.title(a, L.t("ফোল্ডারের রং"), 18));
        LinearLayout r = UI.row(a); r.setPadding(0, UI.dp(a, 16), 0, UI.dp(a, 4));
        final android.app.Dialog[] d = new android.app.Dialog[1];
        for (int i = 0; i < Th.FOLDER.length; i++) {
            final int idx = i;
            View c = new View(a); c.setBackground(UI.round(Th.FOLDER[i], UI.dp(a, 16)));
            c.setOnClickListener(v -> { Db.get(a).putFolder(p, idx); d[0].dismiss(); refresh(); });
            r.addView(c, UI.lpm(a, UI.dp(a, 32), UI.dp(a, 32), 0, 0, 8, 0));
        }
        l.addView(r);
        d[0] = UI.sheet(a, l); d[0].show();
    }

    void addMenu() {
        UI.menu(a, null, new String[]{"upload", "folder", "phone"}, new String[]{L.t("ফাইল আপলোড"), L.t("নতুন ফোল্ডার"), L.t("ফোন থেকে পুরো ফোল্ডার আপলোড")}, i -> {
            if (i == 0) { a.pickFolder = path; a.pickFiles(null); }
            else if (i == 1) UI.prompt(a, L.t("নতুন ফোল্ডার"), L.t("ফোল্ডারের নাম"), "", false, s -> {
                if (s.isEmpty() || s.contains("/")) return;
                Db.get(a).putFolder((path.equals("/") ? "" : path) + "/" + s, 0); refresh(); });
            else { a.select(3); UI.toast(a, L.t("ফোল্ডারে লম্বা চাপ দিয়ে \"ক্লাউডে আপলোড\" বেছে নিন")); }
        });
    }

    void sortMenu() {
        UI.menu(a, L.t("সাজান"), new String[]{"refresh", "sort", "pie"}, new String[]{L.t("নতুন আগে"), L.t("নাম অনুযায়ী"), L.t("বড় আগে")}, i -> { sort = i; refresh(); });
    }

    void paintSel() {
        selBar.setVisibility(sel.isEmpty() ? View.GONE : View.VISIBLE);
        selCount.setText(UI.bn(sel.size()) + L.t("টি নির্বাচিত"));
    }

    void selAction(String act) {
        Db db = Db.get(a);
        List<Db.F> fs = new ArrayList<>(); for (Long id : sel) { Db.F f = db.file(id); if (f != null) fs.add(f); }
        switch (act) {
            case "close": sel.clear(); refresh(); break;
            case "download": for (Db.F f : fs) db.enqueue(1, null, null, f.name, f.size, false, f.id); Worker.kick(a); UI.toast(a, UI.bn(fs.size()) + L.t("টি ফাইল ডাউনলোড হবে")); sel.clear(); refresh(); break;
            case "starf": bg(() -> { for (Db.F f : fs) { f.star = true; String e = Cloud.saveMeta(a, f); if (e != null) return e; } return null; }); sel.clear(); break;
            case "move": Tools.pickCloudFolder(a, path, dest -> { bg(() -> { for (Db.F f : fs) { f.folder = dest; String e = Cloud.saveMeta(a, f); if (e != null) return e; } return null; }); sel.clear(); }); break;
            case "trash": bg(() -> Cloud.trash(a, fs)); sel.clear(); UI.toast(a, L.t("রিসাইকেল বিনে সরানো হয়েছে")); break;
        }
    }

    interface Job { String run(); }
    void bg(Job j) {
        android.app.Dialog d = UI.progress(a, L.t("হচ্ছে…")); d.show();
        new Thread(() -> { String e = j.run(); a.runOnUiThread(() -> { d.dismiss(); if (e != null) UI.toast(a, e); refresh(); }); }).start();
    }

    // ------------------------------------------------------------------ adapter
    class Adapter extends BaseAdapter {
        public int getCount() { return items.size(); }
        public Object getItem(int i) { return items.get(i); }
        public long getItemId(int i) { return i; }
        public View getView(int pos, View cv, ViewGroup parent) {
            boolean g = gridMode;
            Object o = items.get(pos);
            return g ? gridCell(o) : listRow(o);
        }
    }

    View gridCell(Object o) {
        LinearLayout c = UI.col(a);
        c.setBackground(UI.round(Th.surface, UI.dp(a, 22)));
        c.setPadding(UI.dp(a, 6), UI.dp(a, 6), UI.dp(a, 6), UI.dp(a, 8));
        FrameLayout pic = new FrameLayout(a);
        pic.setBackground(UI.round(Th.surface2, UI.dp(a, 14)));
        pic.setClipToOutline(true);
        int h = UI.dp(a, 86);
        String name; String subTxt;
        if (o instanceof String) {
            String p = (String) o; name = L.folder(p.substring(p.lastIndexOf('/') + 1));
            long[] fi = info(p); int col = Th.FOLDER[(int) fi[1] % Th.FOLDER.length];
            UI.IconView iv = new UI.IconView(a, "folder", col); iv.scale(0.45f);
            pic.setBackground(UI.round(Th.alpha(col, 0.12f), UI.dp(a, 14)));
            pic.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            subTxt = UI.bn(fi[0]) + L.t("টি ফাইল");
        } else {
            Db.F f = (Db.F) o; name = f.name; subTxt = UI.size(f.size);
            String ic = f.icon(); int col = Icons.colorFor(ic);
            UI.IconView iv = new UI.IconView(a, f.enc ? "lock" : ic, col); iv.scale(0.4f);
            pic.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            if (f.thumb != 0 && !f.enc) {
                ImageView im = new ImageView(a); im.setScaleType(ImageView.ScaleType.CENTER_CROP);
                pic.addView(im, new FrameLayout.LayoutParams(-1, -1)); Thumbs.cloud(im, a, f);
                if (ic.equals("video")) { UI.IconView pl = new UI.IconView(a, "play", 0xFFFFFFFF); pl.scale(0.5f); pl.setBackground(UI.round(0x66000000, UI.dp(a, 14)));
                    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(UI.dp(a, 28), UI.dp(a, 28), Gravity.CENTER); pic.addView(pl, lp); }
            }
            if (f.star) { UI.IconView st = new UI.IconView(a, "starf", Th.warn); st.scale(0.6f);
                pic.addView(st, new FrameLayout.LayoutParams(UI.dp(a, 22), UI.dp(a, 22), Gravity.TOP | Gravity.END)); }
            if (sel.contains(f.id)) { View ov = new View(a); ov.setBackground(UI.round(Th.alpha(Th.a1, 0.35f), UI.dp(a, 14), UI.dp(a, 3), Th.a1)); pic.addView(ov, new FrameLayout.LayoutParams(-1, -1)); }
        }
        c.addView(pic, UI.lp(UI.MP, h));
        TextView t = UI.text(a, name, 12.5f, Th.ink, Th.bold); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        c.addView(t, UI.lpm(a, UI.MP, UI.WC, 2, 6, 2, 0));
        TextView s = UI.text(a, subTxt, 11, Th.sub, null); s.setSingleLine(true); c.addView(s, UI.lpm(a, UI.MP, UI.WC, 2, 0, 2, 0));
        return c;
    }

    View listRow(Object o) {
        LinearLayout r = UI.row(a);
        r.setPadding(UI.dp(a, 12), UI.dp(a, 12), UI.dp(a, 12), UI.dp(a, 12));
        r.setBackground(UI.round(Th.surface, UI.dp(a, 24)));
        FrameLayout pic = new FrameLayout(a); pic.setClipToOutline(true);
        String name, subTxt;
        if (o instanceof String) {
            String p = (String) o; name = L.folder(p.substring(p.lastIndexOf('/') + 1));
            long[] fi = info(p); int col = Th.FOLDER[(int) fi[1] % Th.FOLDER.length];
            pic.addView(UI.badge(a, "folder", col, 44));
            subTxt = UI.bn(fi[0]) + L.t("টি ফাইল");
        } else {
            Db.F f = (Db.F) o; name = f.name; subTxt = UI.size(f.size) + " · " + UI.date(f.date) + (f.enc ? " · 🔒" : "") + (f.star ? " · ★" : "");
            String ic = f.icon();
            pic.addView(UI.badge(a, f.enc ? "lock" : ic, Icons.colorFor(ic), 44));
            if (f.thumb != 0 && !f.enc) { ImageView im = new ImageView(a); im.setScaleType(ImageView.ScaleType.CENTER_CROP);
                im.setBackground(UI.round(0, UI.dp(a, 12))); im.setClipToOutline(true);
                pic.addView(im, new FrameLayout.LayoutParams(UI.dp(a, 44), UI.dp(a, 44))); Thumbs.cloud(im, a, f); }
            if (sel.contains(f.id)) r.setBackground(UI.round(Th.surface, UI.dp(a, 24), UI.dp(a, 2), Th.ink));
        }
        r.addView(pic, UI.lp(UI.dp(a, 44), UI.dp(a, 44)));
        LinearLayout tc = UI.col(a);
        TextView t = UI.text(a, name, 14.5f, Th.ink, Th.bold); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.MIDDLE); tc.addView(t);
        tc.addView(UI.text(a, subTxt, 12, Th.sub, null));
        r.addView(tc, UI.lpm(a, 0, UI.WC, 12, 0, 0, 0)); ((LinearLayout.LayoutParams) tc.getLayoutParams()).weight = 1;
        return r;
    }
}
