package com.sojib.meghghor;

import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.File;
import java.util.*;

/** Photo & video timeline, grouped by month. "Phone" shows backup status per photo; "Cloud" shows what is in Telegram. */
public class GalleryTab extends MainActivity.Tab {
    static class M { long id, date, size; boolean video; String path; Db.F cloud; }
    int mode = 0; // 0 phone, 1 cloud
    final ArrayList<Object> rows = new ArrayList<>(); // String header or M[] row
    final HashSet<String> backed = new HashSet<>();
    final LinkedHashMap<Long, M> sel = new LinkedHashMap<>();
    ListView lv; BaseAdapter ad; TextView empty, summary; View selBar; TextView selCount; LinearLayout permCard;
    static final int COLS = 4;

    GalleryTab(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout l = UI.col(a);
        l.setPadding(UI.dp(a, 18), UI.dp(a, 22), UI.dp(a, 18), 0);
        LinearLayout top = UI.row(a);
        top.addView(UI.title(a, L.t("গ্যালারি"), 30), UI.lp(0, UI.WC, 1));
        top.addView(UI.segmented(a, new String[]{L.t("ফোন"), L.t("ক্লাউড")}, 0, i -> { mode = i; sel.clear(); refresh(); }));
        l.addView(top);
        summary = UI.text(a, "", 13, Th.sub, null);
        l.addView(summary, UI.lpm(a, UI.MP, UI.WC, 2, 6, 0, 8));

        permCard = UI.card(a);
        permCard.addView(UI.title(a, L.t("ছবি দেখার অনুমতি দিন"), 16));
        permCard.addView(UI.text(a, L.t("গ্যালারি ও ব্যাকআপের জন্য ছবি-ভিডিও পড়ার অনুমতি লাগবে।"), 13, Th.sub, null));
        LinearLayout pb = UI.btn(a, "check", L.t("অনুমতি দিন"), 0); pb.setOnClickListener(v -> a.askMedia());
        permCard.addView(pb, UI.lpm(a, UI.WC, UI.WC, 0, 12, 0, 0));
        l.addView(permCard, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 10));

        FrameLayout fr = new FrameLayout(a);
        lv = new ListView(a); lv.setDivider(null); lv.setSelector(new android.graphics.drawable.ColorDrawable(0));
        lv.setPadding(0, 0, 0, UI.dp(a, 110)); lv.setClipToPadding(false);
        ad = new BaseAdapter() {
            public int getCount() { return rows.size(); }
            public Object getItem(int i) { return rows.get(i); }
            public long getItemId(int i) { return i; }
            public int getViewTypeCount() { return 2; }
            public int getItemViewType(int i) { return rows.get(i) instanceof String ? 0 : 1; }
            public View getView(int i, View cv, ViewGroup p) { return rowView(rows.get(i), cv); }
        };
        lv.setAdapter(ad);
        fr.addView(lv, new FrameLayout.LayoutParams(-1, -1));
        empty = UI.text(a, "", 14.5f, Th.sub, null); empty.setGravity(Gravity.CENTER);
        fr.addView(empty, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        LinearLayout sb = UI.row(a);
        sb.setBackground(UI.round(Th.ink, UI.dp(a, 22)));
        sb.setPadding(UI.dp(a, 14), UI.dp(a, 6), UI.dp(a, 6), UI.dp(a, 6));
        selCount = UI.text(a, "", 14.5f, Th.surface, Th.bold); sb.addView(selCount, UI.lp(0, UI.WC, 1));
        String[][] acts = {{"cloudup", L.t("ব্যাকআপ")}, {"share", L.t("শেয়ার")}, {"broom", L.t("ফোন থেকে মুছুন")}, {"close", L.t("বাতিল")}};
        for (String[] ac : acts) { View b = UI.iconBtn(a, ac[0], ac[1], Th.surface); b.setOnClickListener(v -> selAction(ac[0])); sb.addView(b); }
        selBar = sb; sb.setVisibility(View.GONE);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); sp.bottomMargin = UI.dp(a, 88);
        fr.addView(sb, sp);
        l.addView(fr, UI.lp(UI.MP, 0, 1));
        return l;
    }

    @Override void refresh() {
        if (lv == null) return;
        boolean perm = a.hasMedia();
        permCard.setVisibility(mode == 0 && !perm ? View.VISIBLE : View.GONE);
        new Thread(() -> {
            List<M> all = mode == 0 ? (perm ? localMedia() : new ArrayList<>()) : cloudMedia();
            HashSet<String> bk = Db.get(a).backedPaths();
            a.runOnUiThread(() -> {
                backed.clear(); backed.addAll(bk);
                rows.clear();
                String lastMonth = null; ArrayList<M> cur = new ArrayList<>();
                int done = 0;
                for (M m : all) {
                    String mo = UI.month(m.date);
                    if (!mo.equals(lastMonth)) { flush(cur); rows.add(mo); lastMonth = mo; }
                    cur.add(m); if (cur.size() == COLS) flush(cur);
                    if (mode == 0 && m.path != null && backed.contains(m.path)) done++;
                }
                flush(cur);
                ad.notifyDataSetChanged();
                if (mode == 0) summary.setText(UI.bn(all.size()) + L.t("টি ছবি-ভিডিও · ") + UI.bn(done) + L.t("টি ক্লাউডে ব্যাকআপ ✓ · লম্বা চাপে নির্বাচন"));
                else summary.setText(L.t("ক্লাউডে ") + UI.bn(all.size()) + L.t("টি ছবি-ভিডিও"));
                empty.setVisibility(all.isEmpty() && (mode == 1 || perm) ? View.VISIBLE : View.GONE);
                empty.setText(mode == 0 ? L.t("ফোনে কোনো ছবি পাওয়া যায়নি") : L.t("ক্লাউডে এখনো কোনো ছবি নেই"));
                paintSel();
            });
        }).start();
    }
    void flush(ArrayList<M> cur) { if (!cur.isEmpty()) { rows.add(cur.toArray(new M[0])); cur.clear(); } }

    List<M> localMedia() {
        List<M> out = new ArrayList<>();
        for (int v = 0; v < 2; v++) {
            Uri u = v == 0 ? MediaStore.Images.Media.EXTERNAL_CONTENT_URI : MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
            String[] proj = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATA, "datetaken"};
            try (Cursor c = a.getContentResolver().query(u, proj, null, null, null)) {
                if (c == null) continue;
                while (c.moveToNext()) {
                    M m = new M(); m.id = c.getLong(0); m.video = v == 1; m.size = c.getLong(2); m.path = c.getString(3);
                    long taken = c.isNull(4) ? 0 : c.getLong(4); m.date = taken > 0 ? taken : c.getLong(1) * 1000L;
                    out.add(m);
                }
            } catch (Exception ignored) {}
        }
        Collections.sort(out, (x, y) -> Long.compare(y.date, x.date));
        return out;
    }

    List<M> cloudMedia() {
        List<M> out = new ArrayList<>();
        for (Db.F f : Db.get(a).files("(mime LIKE 'image%' OR mime LIKE 'video%') AND folder NOT LIKE '/.trash%'", null, "date DESC")) {
            M m = new M(); m.id = -f.id; m.cloud = f; m.video = f.mime.startsWith("video"); m.date = f.mtime > 0 ? f.mtime : f.date; m.size = f.size;
            out.add(m);
        }
        Collections.sort(out, (x, y) -> Long.compare(y.date, x.date));
        return out;
    }

    static class Cell { FrameLayout box; ImageView iv; View play, ck, ov; }

    /** Rows are recycled while scrolling: only the pictures and badges change. */
    View rowView(Object o, View cv) {
        if (o instanceof String) {
            TextView t = cv instanceof TextView ? (TextView) cv : UI.text(a, "", 15, Th.ink, Th.bold);
            t.setPadding(UI.dp(a, 2), UI.dp(a, 14), 0, UI.dp(a, 8)); t.setText((String) o);
            return t;
        }
        M[] ms = (M[]) o;
        LinearLayout r; Cell[] cells;
        if (cv instanceof LinearLayout && cv.getTag() instanceof Cell[]) { r = (LinearLayout) cv; cells = (Cell[]) cv.getTag(); }
        else {
            r = UI.row(a); cells = new Cell[COLS];
            int w = (a.getResources().getDisplayMetrics().widthPixels - UI.dp(a, 36) - UI.dp(a, 4) * (COLS - 1)) / COLS;
            for (int i = 0; i < COLS; i++) {
                Cell c = new Cell(); c.box = new FrameLayout(a);
                c.box.setBackground(UI.round(Th.surface2, UI.dp(a, 12))); c.box.setClipToOutline(true);
                c.iv = new ImageView(a); c.iv.setScaleType(ImageView.ScaleType.CENTER_CROP); c.box.addView(c.iv, new FrameLayout.LayoutParams(-1, -1));
                UI.IconView pl = new UI.IconView(a, "play", 0xFFFFFFFF); pl.scale(0.45f); pl.setBackground(UI.round(0x55000000, UI.dp(a, 11)));
                FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(UI.dp(a, 22), UI.dp(a, 22), Gravity.BOTTOM | Gravity.START); pp.setMargins(UI.dp(a, 5), 0, 0, UI.dp(a, 5)); c.box.addView(pl, pp); c.play = pl;
                UI.IconView ck = new UI.IconView(a, "cloud", Th.onAccent); ck.scale(0.5f); ck.setBackground(UI.round(Th.alpha(Th.a1, 0.9f), UI.dp(a, 11)));
                FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(UI.dp(a, 22), UI.dp(a, 22), Gravity.TOP | Gravity.END); cp.setMargins(0, UI.dp(a, 5), UI.dp(a, 5), 0); c.box.addView(ck, cp); c.ck = ck;
                c.ov = new View(a); c.ov.setBackground(UI.round(Th.alpha(Th.a1, 0.35f), UI.dp(a, 12), UI.dp(a, 3), Th.a1)); c.box.addView(c.ov, new FrameLayout.LayoutParams(-1, -1));
                LinearLayout.LayoutParams lp = UI.lp(w, w); if (i > 0) lp.leftMargin = UI.dp(a, 4); lp.bottomMargin = UI.dp(a, 4);
                r.addView(c.box, lp); cells[i] = c;
            }
            r.setTag(cells);
        }
        for (int i = 0; i < COLS; i++) {
            Cell c = cells[i];
            if (i >= ms.length) { c.box.setVisibility(View.INVISIBLE); c.box.setOnClickListener(null); c.box.setOnLongClickListener(null); continue; }
            M m = ms[i]; c.box.setVisibility(View.VISIBLE);
            if (m.cloud != null) Thumbs.cloud(c.iv, a, m.cloud); else Thumbs.media(c.iv, a, m.id, m.video);
            c.play.setVisibility(m.video ? View.VISIBLE : View.GONE);
            c.ck.setVisibility(mode == 0 && m.path != null && backed.contains(m.path) ? View.VISIBLE : View.GONE);
            c.ov.setVisibility(sel.containsKey(m.id) ? View.VISIBLE : View.GONE);
            c.box.setOnClickListener(v -> tap(m));
            c.box.setOnLongClickListener(v -> { if (mode == 0) { toggle(m); } else cloudMenu(m.cloud); return true; });
        }
        return r;
    }

    void toggle(M m) { if (sel.remove(m.id) == null) sel.put(m.id, m); ad.notifyDataSetChanged(); paintSel(); }

    void tap(M m) {
        if (!sel.isEmpty() && mode == 0) { toggle(m); return; }
        if (m.cloud != null) { a.fetchThen(m.cloud, a::openLocal); return; }
        if (m.path != null && new File(m.path).canRead()) a.openLocal(new File(m.path));
        else {
            Uri u = ContentUris.withAppendedId(m.video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI, m.id);
            try { a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(u, m.video ? "video/*" : "image/*").addFlags(1)); } catch (Exception ignored) {}
        }
    }

    void cloudMenu(Db.F f) {
        UI.menu(a, f.name, new String[]{"eye", "download", "share", "trash"}, new String[]{L.t("খুলুন"), L.t("ফোনে সেভ"), L.t("শেয়ার"), L.t("রিসাইকেল বিনে সরান")}, i -> {
            if (i == 0) a.fetchThen(f, a::openLocal);
            else if (i == 1) { Db.get(a).enqueue(1, null, null, f.name, f.size, false, f.id); Worker.kick(a); UI.toast(a, L.t("ডাউনলোড শুরু হয়েছে")); }
            else if (i == 2) a.fetchThen(f, x -> a.shareLocal(Collections.singletonList(x)));
            else new Thread(() -> { String e = Cloud.trash(a, Collections.singletonList(f));
                a.runOnUiThread(() -> { UI.toast(a, e != null ? e : L.t("রিসাইকেল বিনে সরানো হয়েছে")); refresh(); }); }).start();
        });
    }

    void paintSel() { selBar.setVisibility(sel.isEmpty() ? View.GONE : View.VISIBLE); selCount.setText(UI.bn(sel.size()) + L.t("টি নির্বাচিত")); }

    @Override boolean back() { if (!sel.isEmpty()) { sel.clear(); ad.notifyDataSetChanged(); paintSel(); return true; } return false; }

    void selAction(String act) {
        List<M> ms = new ArrayList<>(sel.values());
        switch (act) {
            case "close": sel.clear(); ad.notifyDataSetChanged(); paintSel(); break;
            case "cloudup": {
                Db db = Db.get(a); int n = 0;
                for (M m : ms) if (m.path != null && !backed.contains(m.path) && !db.queued(m.path)) { File f = new File(m.path);
                    db.enqueue(0, m.path, "/ছবি/" + UI.monthData(m.date), f.getName(), f.length(), false, 0); n++; }
                Worker.kick(a); UI.toast(a, UI.bn(n) + L.t("টি আপলোড তালিকায়")); sel.clear(); refresh(); break;
            }
            case "share": { List<File> fs = new ArrayList<>(); for (M m : ms) if (m.path != null) fs.add(new File(m.path)); if (!fs.isEmpty()) a.shareLocal(fs); break; }
            case "broom": Tools.deleteLocalMedia(a, ms, backed, () -> { sel.clear(); refresh(); }); break;
        }
    }
}
