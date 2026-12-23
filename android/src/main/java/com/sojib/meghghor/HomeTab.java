package com.sojib.meghghor;

import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Calendar;
import java.util.List;

/** Home: greeting, search, the cloud hero card, vault, backup, live queue and the library. */
public class HomeTab extends MainActivity.Tab {
    LinearLayout list, recent; TextView recentTitle; long lastCount; int cPend, cFail; TextView greet, name, avatarTxt, heroCount, heroSub, backupSt, vaultSt, qName, qLabel; UI.Bar qBar; LinearLayout qCard; View dot;
    Worker.L wl;

    HomeTab(MainActivity a) { super(a); }

    @Override View build() {
        ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false);
        list = UI.col(a); int p = UI.dp(a, 18); list.setPadding(p, UI.dp(a, 22), p, UI.dp(a, 120));
        sv.addView(list);

        // greeting + avatar (opens settings)
        LinearLayout head = UI.row(a);
        LinearLayout hc = UI.col(a);
        greet = UI.text(a, "", 16, Th.sub, null); hc.addView(greet);
        name = UI.title(a, "", 30); name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.END); hc.addView(name);
        head.addView(hc, UI.lp(0, UI.WC, 1));
        FrameLayout av = new FrameLayout(a);
        avatarTxt = UI.text(a, "M", 20, 0xFFFFFFFF, Th.bold); avatarTxt.setGravity(Gravity.CENTER);
        avatarTxt.setBackground(UI.round(Th.hero(), UI.dp(a, 27), UI.dp(a, 3), Th.surface));
        av.addView(avatarTxt, new FrameLayout.LayoutParams(UI.dp(a, 54), UI.dp(a, 54)));
        dot = new View(a); dot.setBackground(UI.round(Th.ok, UI.dp(a, 8), UI.dp(a, 2), Th.surface));
        av.addView(dot, new FrameLayout.LayoutParams(UI.dp(a, 16), UI.dp(a, 16), Gravity.BOTTOM | Gravity.END));
        av.setOnClickListener(v -> Settings.open(a)); av.setContentDescription(L.t("সেটিংস"));
        head.addView(av, UI.lp(UI.dp(a, 56), UI.dp(a, 56)));
        list.addView(head, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 18));

        // search pill
        LinearLayout search = UI.row(a);
        search.setBackground(UI.ripple(UI.round(Th.surface, UI.dp(a, 30)), UI.dp(a, 30)));
        search.setPadding(UI.dp(a, 18), 0, UI.dp(a, 18), 0); search.setMinimumHeight(UI.dp(a, 58));
        search.addView(new UI.IconView(a, "search", Th.ink).scale(0.62f), UI.lp(UI.dp(a, 24), UI.dp(a, 24)));
        search.addView(UI.text(a, L.t("ফাইল, ছবি, ফোল্ডার খুঁজুন"), 15.5f, Th.sub, null), UI.lpm(a, UI.WC, UI.WC, 12, 0, 0, 0));
        search.setOnClickListener(v -> { a.select(1); ((CloudTab) a.tabs[1]).focusSearch(); });
        list.addView(search, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 16));

        // hero: Meghghor cloud
        LinearLayout hero = UI.col(a);
        hero.setBackground(UI.round(Th.hero(), UI.dp(a, 30)));
        hero.setPadding(UI.dp(a, 18), UI.dp(a, 18), UI.dp(a, 18), UI.dp(a, 18));
        LinearLayout hr = UI.row(a);
        UI.Emblem em = new UI.Emblem(a);
        FrameLayout emBox = new FrameLayout(a); emBox.setBackground(UI.round(0xFFFFFFFF, UI.dp(a, 16)));
        emBox.addView(em, new FrameLayout.LayoutParams(-1, -1)); emBox.setPadding(UI.dp(a, 6), UI.dp(a, 6), UI.dp(a, 6), UI.dp(a, 6));
        hr.addView(emBox, UI.lp(UI.dp(a, 50), UI.dp(a, 50)));
        LinearLayout ht = UI.col(a);
        ht.addView(UI.text(a, L.t("মেঘঘর ক্লাউড"), 18, 0xFFFFFFFF, Th.bold));
        LinearLayout st = UI.row(a);
        View g = new View(a); g.setBackground(UI.round(Th.ok, UI.dp(a, 5))); st.addView(g, UI.lp(UI.dp(a, 8), UI.dp(a, 8)));
        st.addView(UI.text(a, L.t("Telegram-এ যুক্ত"), 13, 0xB3FFFFFF, null), UI.lpm(a, UI.WC, UI.WC, 6, 0, 0, 0));
        ht.addView(st);
        hr.addView(ht, UI.lpm(a, 0, UI.WC, 14, 0, 0, 0)); ((LinearLayout.LayoutParams) ht.getLayoutParams()).weight = 1;
        LinearLayout cnt = UI.col(a); cnt.setGravity(Gravity.END);
        heroCount = UI.text(a, "০", 22, 0xFFFFFFFF, Th.bold); heroCount.setGravity(Gravity.END); cnt.addView(heroCount);
        heroSub = UI.text(a, "", 12, 0xB3FFFFFF, null); heroSub.setGravity(Gravity.END); cnt.addView(heroSub);
        hr.addView(cnt);
        hero.addView(hr);
        View div = new View(a); div.setBackgroundColor(0x22FFFFFF); hero.addView(div, UI.lpm(a, UI.MP, 1, 0, 16, 0, 16));
        LinearLayout acts = UI.row(a);
        LinearLayout up = pill("upload", L.t("আপলোড"), true); up.setOnClickListener(v -> { a.pickFolder = "/"; a.pickFiles(null); });
        LinearLayout fo = pill("folder", L.t("ফোল্ডার"), false); fo.setOnClickListener(v -> { a.select(1); ((CloudTab) a.tabs[1]).newFolder(); });
        View sync = new UI.IconView(a, "sync", 0xFFFFFFFF).scale(0.42f);
        sync.setBackground(UI.ripple(UI.round(0x22FFFFFF, UI.dp(a, 26)), UI.dp(a, 26))); sync.setOnClickListener(v -> Tools.syncNow(a)); sync.setContentDescription(L.t("সিঙ্ক"));
        acts.addView(up, UI.lp(0, UI.dp(a, 52), 1.3f)); acts.addView(fo, UI.lpm(a, 0, UI.dp(a, 52), 10, 0, 10, 0)); ((LinearLayout.LayoutParams) fo.getLayoutParams()).weight = 1;
        acts.addView(sync, UI.lp(UI.dp(a, 52), UI.dp(a, 52)));
        hero.addView(acts);
        list.addView(hero, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 14));

        // live queue (only while something is pending or failed)
        qCard = UI.card(a);
        LinearLayout qr = UI.row(a);
        qr.addView(UI.badge(a, "cloudup", Th.ink, 44));
        LinearLayout qt = UI.col(a);
        qName = UI.title(a, "", 15); qName.setSingleLine(true); qName.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE); qt.addView(qName);
        qLabel = UI.text(a, "", 12.5f, Th.sub, null); qt.addView(qLabel);
        qr.addView(qt, UI.lpm(a, 0, UI.WC, 12, 0, 0, 0)); ((LinearLayout.LayoutParams) qt.getLayoutParams()).weight = 1;
        qr.addView(new UI.IconView(a, "next", Th.sub).scale(0.4f), UI.lp(UI.dp(a, 24), UI.dp(a, 24)));
        qCard.addView(qr);
        qBar = new UI.Bar(a); qCard.addView(qBar, UI.lpm(a, UI.MP, UI.dp(a, 6), 0, 12, 0, 0));
        qCard.setOnClickListener(v -> Tools.queue(a));
        list.addView(qCard, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 14));

        // Megh AI
        LinearLayout ai = UI.row(a);
        ai.setBackground(UI.ripple(UI.round(Th.surface, UI.dp(a, 28)), UI.dp(a, 28)));
        ai.setPadding(UI.dp(a, 14), UI.dp(a, 14), UI.dp(a, 16), UI.dp(a, 14));
        ai.addView(new Ai.Orb(a), UI.lp(UI.dp(a, 52), UI.dp(a, 52)));
        LinearLayout at = UI.col(a);
        at.addView(UI.title(a, L.t("মেঘ AI-কে জিজ্ঞেস করুন"), 17));
        at.addView(UI.text(a, L.t("\"আমার PDF খুঁজে দাও\", \"জায়গা খালি করো\"…"), 13, Th.sub, null));
        ai.addView(at, UI.lpm(a, 0, UI.WC, 14, 0, 8, 0)); ((LinearLayout.LayoutParams) at.getLayoutParams()).weight = 1;
        UI.IconView sp = new UI.IconView(a, "ai", Th.onAccent); sp.scale(0.42f); sp.setBackground(UI.round(Th.a1, UI.dp(a, 20)));
        ai.addView(sp, UI.lp(UI.dp(a, 40), UI.dp(a, 40)));
        ai.setOnClickListener(v -> Ai.open(a));
        list.addView(ai, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 12));

        // vault + backup cards
        LinearLayout vault = featureCard("lock", L.t("প্রাইভেট ভল্ট"), null);
        vaultSt = (TextView) vault.getTag();
        vault.setOnClickListener(v -> Settings.vault(a));
        list.addView(vault, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 12));
        LinearLayout backup = featureCard("shield", L.t("অটো ব্যাকআপ"), null);
        backupSt = (TextView) backup.getTag();
        backup.setOnClickListener(v -> Settings.backup(a));
        list.addView(backup, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 22));

        // recent uploads
        recentTitle = sectionTitle(L.t("সাম্প্রতিক"));
        list.addView(recentTitle);
        HorizontalScrollView rh = new HorizontalScrollView(a); rh.setHorizontalScrollBarEnabled(false); rh.setClipToPadding(false);
        recent = UI.row(a); rh.addView(recent);
        list.addView(rh, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 22));

        // library
        list.addView(sectionTitle(L.t("লাইব্রেরি")));
        LinearLayout lib = UI.group(a);
        UI.addRow(lib, UI.navRow(a, "gallery", Th.ink, L.t("ছবি ও ভিডিও"), L.t("ফোন ও ক্লাউডের টাইমলাইন"), v -> a.select(2)));
        UI.addRow(lib, UI.navRow(a, "music", Th.ink, L.t("অডিও"), L.t("গান, ভয়েস, রেকর্ডিং"), v -> { a.select(1); ((CloudTab) a.tabs[1]).showFilter(5); }));
        UI.addRow(lib, UI.navRow(a, "doc", Th.ink, L.t("ডকুমেন্ট"), L.t("PDF, Word, Excel ও আরো"), v -> { a.select(1); ((CloudTab) a.tabs[1]).showFilter(4); }));
        UI.addRow(lib, UI.navRow(a, "star", Th.ink, L.t("স্টার করা"), L.t("গুরুত্বপূর্ণ ফাইল এক জায়গায়"), v -> { a.select(1); ((CloudTab) a.tabs[1]).showFilter(1); }));
        UI.addRow(lib, UI.navRow(a, "note", Th.ink, L.t("নোট"), L.t("ক্লাউডে লেখা নোট, সব ফোনে"), v -> Notes.open(a)));
        UI.addRow(lib, UI.navRow(a, "telegram", Th.ink, L.t("Telegram থেকে আসা"), L.t("চ্যানেলে হাতে পাঠানো ফাইল"), v -> { a.select(1); ((CloudTab) a.tabs[1]).open("/Telegram"); }));
        list.addView(lib, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 22));

        list.addView(sectionTitle(L.t("এই ফোনে")));
        LinearLayout dev = UI.group(a);
        UI.addRow(dev, UI.navRow(a, "phone", Th.ink, L.t("ইন্টারনাল স্টোরেজ"), L.t("সব ফোল্ডার ও ফাইল"), v -> a.select(3)));
        UI.addRow(dev, UI.navRow(a, "download", Th.ink, L.t("ডাউনলোড"), L.t("Download ফোল্ডার"), v -> { a.select(3); ((FilesTab) a.tabs[3]).open("Download"); }));
        UI.addRow(dev, UI.navRow(a, "broom", Th.ink, L.t("জায়গা খালি করুন"), L.t("ব্যাকআপ হওয়া ছবি ফোন থেকে সরান"), v -> Tools.freeUp(a)));
        list.addView(dev);

        wl = (q, pr, label) -> { if (list.isAttachedToWindow()) paintQueue(q, pr, label); };
        Worker.listen(wl);
        return sv;
    }

    TextView sectionTitle(String s) { TextView t = UI.title(a, s, 21); t.setPadding(UI.dp(a, 4), 0, 0, UI.dp(a, 10)); return t; }

    LinearLayout pill(String icon, String label, boolean white) {
        LinearLayout b = UI.row(a); b.setGravity(Gravity.CENTER);
        b.setBackground(UI.ripple(UI.round(white ? 0xFFFFFFFF : 0x22FFFFFF, UI.dp(a, 26)), UI.dp(a, 26)));
        int fg = white ? 0xFF111318 : 0xFFFFFFFF;
        b.addView(new UI.IconView(a, icon, fg).scale(0.62f), UI.lp(UI.dp(a, 22), UI.dp(a, 22)));
        b.addView(UI.text(a, label, 15.5f, fg, Th.bold), UI.lpm(a, UI.WC, UI.WC, 8, 0, 0, 0));
        b.setContentDescription(label);
        return b;
    }

    LinearLayout featureCard(String icon, String title, String sub) {
        LinearLayout c = UI.row(a);
        c.setBackground(UI.ripple(UI.round(Th.surface, UI.dp(a, 28)), UI.dp(a, 28)));
        c.setPadding(UI.dp(a, 16), UI.dp(a, 16), UI.dp(a, 16), UI.dp(a, 16));
        UI.IconView ic = new UI.IconView(a, icon, 0xFFFFFFFF); ic.scale(0.45f); ic.setBackground(UI.round(Th.hero(), UI.dp(a, 18)));
        c.addView(ic, UI.lp(UI.dp(a, 52), UI.dp(a, 52)));
        LinearLayout t = UI.col(a);
        t.addView(UI.title(a, title, 17));
        TextView s = UI.text(a, sub == null ? "" : sub, 13, Th.sub, null); t.addView(s);
        c.addView(t, UI.lpm(a, 0, UI.WC, 14, 0, 8, 0)); ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        UI.IconView ar = new UI.IconView(a, "next", Th.ink); ar.scale(0.38f); ar.setBackground(UI.round(Th.surface2, UI.dp(a, 20)));
        c.addView(ar, UI.lp(UI.dp(a, 40), UI.dp(a, 40)));
        c.setTag(s);
        return c;
    }

    void paintQueue(Db.Q q, float pr, String label) {
        if (qCard == null) return;
        long now = System.currentTimeMillis();
        if (q == null || now - lastCount > 2500) { Db db = Db.get(a); cPend = db.pending(); cFail = db.failedCount(); lastCount = now; }
        int pend = cPend, failed = cFail;
        if (q == null && pend == 0 && failed == 0) { qCard.setVisibility(View.GONE); refreshStats(); return; }
        qCard.setVisibility(View.VISIBLE);
        if (q != null) {
            qName.setText((q.kind == 0 ? L.t("আপলোড: ") : L.t("ডাউনলোড: ")) + q.name);
            qLabel.setText(label + " · " + UI.bn(Math.round(pr * 100)) + L.t("% · বাকি ") + UI.bn(pend));
            qBar.color(0); qBar.set(pr);
        } else if (pend > 0) { qName.setText(UI.bn(pend) + L.t("টি ফাইল অপেক্ষায়")); qLabel.setText(Worker.busy() ? L.t("চলছে…") : L.t("শর্ত মিললে শুরু হবে (Wi-Fi / চার্জ)")); qBar.set(0); }
        else { qName.setText(UI.bn(failed) + L.t("টি ফাইল আপলোড হয়নি")); qLabel.setText(L.t("ট্যাপ করে আবার চেষ্টা করুন")); qBar.color(Th.err); qBar.set(1); }
        if (q == null) refreshStats();
    }

    void refreshStats() {
        long[] cs = Db.get(a).cloudStats();
        heroCount.setText(UI.bn(cs[0]));
        heroSub.setText(L.t("ফাইল · ") + UI.size(cs[1]));
    }

    @Override void refresh() {
        if (list == null) return;
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        greet.setText(h < 5 ? L.t("শুভ রাত্রি") : h < 12 ? L.t("শুভ সকাল") : h < 16 ? L.t("শুভ দুপুর") : h < 19 ? L.t("শুভ বিকেল") : L.t("শুভ সন্ধ্যা"));
        Tg tg = Tg.get(a);
        String fn = tg.me == null ? L.t("স্বাগতম") : tg.me.firstName;
        name.setText(fn);
        avatarTxt.setText(fn.isEmpty() ? "M" : fn.substring(0, 1).toUpperCase());
        dot.setVisibility(tg.ready() ? View.VISIBLE : View.GONE);
        refreshStats();
        Prefs p = new Prefs(a);
        boolean enc = p.encrypt() && !p.encPass().isEmpty();
        vaultSt.setText((enc ? L.t("● AES-256 এনক্রিপশন চালু") : L.t("এনক্রিপশন বন্ধ")) + (p.pin().isEmpty() ? L.t(" · পিন নেই") : L.t(" · পিন সুরক্ষিত")));
        vaultSt.setTextColor(enc ? Th.ok : Th.sub);
        backupSt.setText(p.autoBackup() ? L.t("● চালু · ") + UI.bn(p.backupDirs().size()) + L.t("টি ফোল্ডার · শেষ ") + UI.ago(p.l("lastRun", 0)) : L.t("বন্ধ · ছবি, WhatsApp, ডাউনলোড নিজে থেকে রাখুন"));
        backupSt.setTextColor(p.autoBackup() ? Th.ok : Th.sub);
        lastCount = 0;
        paintQueue(Worker.current, Worker.curP, Worker.curLabel);
        paintRecent();
    }

    void paintRecent() {
        List<Db.F> fs = Db.get(a).files("folder NOT LIKE '/.trash%'", null, "date DESC LIMIT 12");
        recent.removeAllViews();
        recentTitle.setVisibility(fs.isEmpty() ? View.GONE : View.VISIBLE);
        ((View) recent.getParent()).setVisibility(fs.isEmpty() ? View.GONE : View.VISIBLE);
        int w = UI.dp(a, 118);
        for (Db.F f : fs) {
            LinearLayout c = UI.col(a);
            FrameLayout pic = new FrameLayout(a); pic.setBackground(UI.round(Th.surface, UI.dp(a, 22))); pic.setClipToOutline(true);
            String ic = f.icon();
            View b = UI.badge(a, f.enc ? "lock" : ic, Icons.colorFor(ic), 48);
            pic.addView(b, new FrameLayout.LayoutParams(UI.dp(a, 48), UI.dp(a, 48), Gravity.CENTER));
            if (f.thumb != 0 && !f.enc) { ImageView iv = new ImageView(a); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); pic.addView(iv, new FrameLayout.LayoutParams(-1, -1)); Thumbs.cloud(iv, a, f); }
            c.addView(pic, UI.lp(w, w));
            TextView n = UI.text(a, f.name, 12.5f, Th.ink, Th.bold); n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            c.addView(n, UI.lpm(a, w, UI.WC, 2, 6, 2, 0));
            c.addView(UI.text(a, UI.size(f.size), 11.5f, Th.sub, null), UI.lpm(a, w, UI.WC, 2, 0, 2, 0));
            c.setOnClickListener(v -> a.fetchThen(f, a::openLocal));
            recent.addView(c, UI.lpm(a, w, UI.WC, 0, 0, 10, 0));
        }
    }
}
