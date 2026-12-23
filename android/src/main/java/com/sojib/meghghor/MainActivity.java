package com.sojib.meghghor;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.graphics.Typeface;
import android.widget.*;
import org.drinkless.tdlib.TdApi;
import java.io.*;
import java.util.*;

/** Hosts the Telegram login flow, the five tabs, overlays and the app lock. */
public class MainActivity extends Activity {
    public static final int REQ_PICK = 11, REQ_DELETE = 12, REQ_PERM = 13;
    FrameLayout root, content; LinearLayout nav; final ArrayList<View> overlays = new ArrayList<>();
    Tab[] tabs; int cur = -1; boolean mainShown; Tg tg; Tg.AuthL authL;
    long pausedAt = 0; boolean locked; Intent pendingShare;
    public UI.StrCb pickCb; public Runnable deleteCb;

    public abstract static class Tab {
        final MainActivity a; View view;
        Tab(MainActivity a) { this.a = a; }
        abstract View build();
        void refresh() {}
        boolean back() { return false; }
        View get() { if (view == null) view = build(); return view; }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        L.load(this);
        Th.load(this);
        Window w = getWindow();
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | (Th.dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0)));
        root = new FrameLayout(this);
        root.setBackground(UI.screenBg());
        root.setFitsSystemWindows(true);
        setContentView(root);
        if (isShare(getIntent())) pendingShare = getIntent();
        locked = !new Prefs(this).pin().isEmpty();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        boolean crashed = showCrash();
        if (b == null && !crashed && Intro.due(this)) {
            try { Intro.show(this, this::startFlow); } catch (Throwable t) { App.save(this, t); startFlow(); }
        } else startFlow();
    }

    /** If the app crashed last time, show what happened so it can be sent to the developer. */
    boolean showCrash() {
        File f = new File(getFilesDir(), "crash.txt");
        if (!f.exists()) return false;
        String txt; try { txt = Notes.read(f); } catch (Exception e) { txt = String.valueOf(e); }
        f.delete();
        final String report = txt;
        LinearLayout l = UI.col(this);
        l.addView(UI.title(this, L.t("আগেরবার অ্যাপ বন্ধ হয়ে গিয়েছিল"), 19));
        l.addView(UI.text(this, L.t("নিচের লেখাটা কপি করে ডেভেলপারকে পাঠান, দ্রুত ঠিক হবে।"), 13.5f, Th.sub, null), UI.lpm(this, UI.MP, UI.WC, 0, 6, 0, 10));
        TextView t = UI.text(this, report.length() > 1800 ? report.substring(0, 1800) : report, 11, Th.ink, Typeface.MONOSPACE);
        t.setTextIsSelectable(true); t.setBackground(UI.round(Th.surface2, UI.dp(this, 14))); t.setPadding(UI.dp(this, 12), UI.dp(this, 10), UI.dp(this, 12), UI.dp(this, 10));
        l.addView(t);
        LinearLayout r = UI.row(this); r.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        LinearLayout cp = UI.btn(this, "copy", L.t("কপি"), 1);
        cp.setOnClickListener(v -> { ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("Meghghor crash", report)); UI.toast(this, L.t("কপি হয়েছে")); });
        LinearLayout ok = UI.btn(this, null, L.t("ঠিক আছে"), 0); ok.setOnClickListener(v -> d[0].dismiss());
        r.addView(cp); r.addView(ok, UI.lpm(this, UI.WC, UI.WC, 10, 0, 0, 0));
        l.addView(r, UI.lpm(this, UI.MP, UI.WC, 0, 14, 0, 0));
        d[0] = UI.sheet(this, l); d[0].setOnDismissListener(x -> { if (!mainShown && Intro.due(this)) Intro.show(this, this::startFlow); });
        d[0].show();
        return true;
    }

    void startFlow() {
        if (!new Prefs(this).hasKeys()) { showKeys(); return; }
        tg = Tg.get(this);
        if (authL != null) tg.removeAuth(authL);
        authL = this::onAuth;
        tg.addAuth(authL);
        loading(L.t("Telegram-এর সাথে যুক্ত হচ্ছে…"));
    }

    @Override protected void onDestroy() { super.onDestroy(); if (tg != null && authL != null) tg.removeAuth(authL); }

    // ================================================================== login
    void onAuth(TdApi.AuthorizationState s) {
        if (s instanceof TdApi.AuthorizationStateReady) { if (!mainShown) showMain(); return; }
        mainShown = false;
        if (s instanceof TdApi.AuthorizationStateWaitTdlibParameters) { tg.sendParams(); loading(L.t("প্রস্তুত হচ্ছে…")); }
        else if (s instanceof TdApi.AuthorizationStateWaitPhoneNumber) showPhone();
        else if (s instanceof TdApi.AuthorizationStateWaitCode) showCode((TdApi.AuthorizationStateWaitCode) s);
        else if (s instanceof TdApi.AuthorizationStateWaitPassword) showPassword((TdApi.AuthorizationStateWaitPassword) s);
        else if (s instanceof TdApi.AuthorizationStateWaitRegistration) message(L.t("এই নম্বরে Telegram অ্যাকাউন্ট নেই"), L.t("আগে Telegram অ্যাপে অ্যাকাউন্ট খুলুন, তারপর আবার চেষ্টা করুন।"), true);
        else if (s instanceof TdApi.AuthorizationStateWaitEmailAddress || s instanceof TdApi.AuthorizationStateWaitEmailCode)
            message(L.t("ইমেইল যাচাই দরকার"), L.t("Telegram এই অ্যাকাউন্টে ইমেইল যাচাই চাইছে। Telegram অ্যাপে একবার লগইন করে আবার চেষ্টা করুন।"), true);
        else if (s instanceof TdApi.AuthorizationStateLoggingOut || s instanceof TdApi.AuthorizationStateClosing || s instanceof TdApi.AuthorizationStateClosed) loading(L.t("বের হচ্ছে…"));
    }

    LinearLayout authPage(String title, String sub) {
        root.removeAllViews(); overlays.clear();
        ScrollView sv = new ScrollView(this); sv.setFillViewport(true);
        LinearLayout l = UI.col(this); l.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = UI.dp(this, 26); l.setPadding(p, UI.dp(this, 50), p, p);
        UI.Emblem e = new UI.Emblem(this); l.addView(e, UI.lp(UI.dp(this, 92), UI.dp(this, 92)));
        TextView app = UI.title(this, L.t("মেঘঘর"), 30); app.setGravity(Gravity.CENTER); l.addView(app, UI.lpm(this, UI.MP, UI.WC, 0, 14, 0, 0));
        TextView tag = UI.text(this, L.t("আপনার Telegram-এ আনলিমিটেড ক্লাউড"), 14, Th.sub, null); tag.setGravity(Gravity.CENTER); l.addView(tag);
        LinearLayout card = UI.card(this);
        card.addView(UI.title(this, title, 20));
        if (sub != null) card.addView(UI.text(this, sub, 14, Th.sub, null), UI.lpm(this, UI.MP, UI.WC, 0, 6, 0, 14));
        l.addView(card, UI.lpm(this, UI.MP, UI.WC, 0, 28, 0, 0));
        sv.addView(l); root.addView(sv);
        return card;
    }

    void loading(String msg) {
        LinearLayout c = authPage(msg, null);
        ProgressBar pb = new ProgressBar(this); pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Th.a1));
        c.addView(pb, UI.lpm(this, UI.dp(this, 44), UI.dp(this, 44), 0, 16, 0, 0));
    }

    void message(String t, String s, boolean retry) {
        LinearLayout c = authPage(t, s);
        if (retry) { LinearLayout b = UI.btn(this, "back", L.t("অন্য নম্বর দিন"), 0); b.setOnClickListener(v -> tg.logout()); c.addView(b); }
    }

    void showKeys() {
        LinearLayout c = authPage(L.t("প্রথমবার সেটআপ"), L.t("Telegram-এর সাথে যুক্ত হতে একবার API ID ও API Hash লাগবে। my.telegram.org-এ লগইন করে \"API development tools\" থেকে এগুলো পাবেন (ফ্রি, ১ মিনিট)।"));
        EditText id = UI.input(this, L.t("API ID (যেমন 1234567)"), InputType.TYPE_CLASS_NUMBER);
        EditText hash = UI.input(this, "API Hash", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        c.addView(id, UI.lpm(this, UI.MP, UI.WC, 0, 0, 0, 10)); c.addView(hash, UI.lpm(this, UI.MP, UI.WC, 0, 0, 0, 14));
        LinearLayout open = UI.btn(this, "next", L.t("my.telegram.org খুলুন"), 1);
        open.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://my.telegram.org/apps"))));
        c.addView(open, UI.lpm(this, UI.MP, UI.WC, 0, 0, 0, 10));
        LinearLayout go = UI.btn(this, "check", L.t("সংরক্ষণ করে এগিয়ে যান"), 0);
        go.setOnClickListener(v -> {
            String a = id.getText().toString().trim(), h = hash.getText().toString().trim();
            if (a.isEmpty() || h.length() < 20) { UI.toast(this, L.t("সঠিক API ID ও Hash দিন")); return; }
            Prefs p = new Prefs(this); p.put("apiId", Integer.parseInt(a)); p.put("apiHash", h);
            startFlow();
            if (tg.auth instanceof TdApi.AuthorizationStateWaitTdlibParameters) tg.sendParams();
        });
        c.addView(go);
        c.addView(UI.text(this, L.t("এই তথ্য শুধু আপনার ফোনেই থাকে। ডেভেলপার চাইলে Config.java-তে বসিয়ে বিল্ড করলে ব্যবহারকারীদের এটা দেখতে হবে না।"), 12, Th.sub, null), UI.lpm(this, UI.MP, UI.WC, 0, 12, 0, 0));
    }

    void showPhone() {
        LinearLayout c = authPage(L.t("Telegram দিয়ে লগইন"), L.t("দেশের কোডসহ আপনার Telegram নম্বর দিন। কোডটি আপনার Telegram অ্যাপে যাবে।"));
        LinearLayout codes = UI.row(this);
        EditText ph = UI.input(this, "+974 5xxx xxxx", InputType.TYPE_CLASS_PHONE);
        String[] cc = {"+880", "+974", "+966", "+971", "+968", "+965", "+60"};
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
        for (String k : cc) { TextView t = UI.chip(this, k, false); t.setOnClickListener(v -> { ph.setText(k + " "); ph.setSelection(ph.length()); });
            codes.addView(t, UI.lpm(this, UI.WC, UI.WC, 0, 0, 8, 0)); }
        hs.addView(codes);
        c.addView(hs, UI.lpm(this, UI.MP, UI.WC, 0, 0, 0, 10));
        c.addView(ph, UI.lpm(this, UI.MP, UI.WC, 0, 0, 0, 14));
        LinearLayout go = UI.btn(this, "telegram", L.t("কোড পাঠান"), 0);
        go.setOnClickListener(v -> {
            String n = ph.getText().toString().replaceAll("[^+0-9]", "");
            if (n.length() < 8) { UI.toast(this, L.t("সঠিক নম্বর দিন")); return; }
            Dialog d = UI.progress(this, L.t("কোড পাঠানো হচ্ছে…")); d.show();
            TdApi.PhoneNumberAuthenticationSettings st = new TdApi.PhoneNumberAuthenticationSettings(); st.authenticationTokens = new String[0];
            tg.sendUi(new TdApi.SetAuthenticationPhoneNumber(n, st), r -> { d.dismiss(); err(r); });
        });
        c.addView(go);
        LinearLayout keys = UI.btn(this, "key", L.t("API কী বদলান"), 2);
        keys.setOnClickListener(v -> { if (Config.API_ID == 0) showKeys(); });
        if (Config.API_ID == 0) c.addView(keys, UI.lpm(this, UI.MP, UI.WC, 0, 10, 0, 0));
    }

    void showCode(TdApi.AuthorizationStateWaitCode s) {
        String where = L.t("আপনার Telegram অ্যাপে");
        TdApi.AuthenticationCodeType t = s.codeInfo.type;
        if (t instanceof TdApi.AuthenticationCodeTypeSms) where = L.t("SMS-এ");
        else if (t instanceof TdApi.AuthenticationCodeTypeCall) where = L.t("ফোন কলে");
        LinearLayout c = authPage(L.t("কোড দিন"), where + L.t(" একটি কোড পাঠানো হয়েছে (") + s.codeInfo.phoneNumber + ")।");
        EditText code = UI.input(this, L.t("কোড"), InputType.TYPE_CLASS_NUMBER);
        code.setTextSize(22); code.setLetterSpacing(0.3f); code.setGravity(Gravity.CENTER);
        c.addView(code, UI.lpm(this, UI.MP, UI.WC, 0, 0, 0, 14));
        Runnable submit = () -> {
            String k = code.getText().toString().trim(); if (k.length() < 4) return;
            Dialog d = UI.progress(this, L.t("যাচাই হচ্ছে…")); d.show();
            tg.sendUi(new TdApi.CheckAuthenticationCode(k), r -> { d.dismiss(); err(r); });
        };
        code.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c2, int d) {}
            public void onTextChanged(CharSequence a, int b, int c2, int d) {}
            public void afterTextChanged(android.text.Editable e) { int want = t instanceof TdApi.AuthenticationCodeTypeTelegramMessage ? ((TdApi.AuthenticationCodeTypeTelegramMessage) t).length : t instanceof TdApi.AuthenticationCodeTypeSms ? ((TdApi.AuthenticationCodeTypeSms) t).length : 0;
                if (want > 0 && e.length() == want) submit.run(); }
        });
        LinearLayout go = UI.btn(this, "check", L.t("লগইন"), 0); go.setOnClickListener(v -> submit.run()); c.addView(go);
        LinearLayout again = UI.btn(this, "refresh", L.t("আবার কোড পাঠান"), 2);
        again.setOnClickListener(v -> tg.sendUi(new TdApi.ResendAuthenticationCode(), this::err));
        c.addView(again, UI.lpm(this, UI.MP, UI.WC, 0, 10, 0, 0));
        LinearLayout other = UI.btn(this, "back", L.t("অন্য নম্বর"), 2); other.setOnClickListener(v -> tg.logout());
        c.addView(other, UI.lpm(this, UI.MP, UI.WC, 0, 10, 0, 0));
        code.requestFocus();
    }

    void showPassword(TdApi.AuthorizationStateWaitPassword s) {
        LinearLayout c = authPage(L.t("টু-স্টেপ পাসওয়ার্ড"), L.t("আপনার Telegram-এ টু-স্টেপ ভেরিফিকেশন চালু আছে।") + (s.passwordHint.isEmpty() ? "" : L.t(" ইঙ্গিত: ") + s.passwordHint));
        EditText pw = UI.input(this, L.t("পাসওয়ার্ড"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        c.addView(pw, UI.lpm(this, UI.MP, UI.WC, 0, 0, 0, 14));
        LinearLayout go = UI.btn(this, "lock", L.t("লগইন"), 0);
        go.setOnClickListener(v -> { Dialog d = UI.progress(this, L.t("যাচাই হচ্ছে…")); d.show();
            tg.sendUi(new TdApi.CheckAuthenticationPassword(pw.getText().toString()), r -> { d.dismiss(); err(r); }); });
        c.addView(go);
    }

    void err(TdApi.Object r) {
        if (r instanceof TdApi.Error) {
            String m = ((TdApi.Error) r).message;
            if (m.contains("PHONE_CODE_INVALID")) m = L.t("কোড ভুল");
            else if (m.contains("PASSWORD_HASH_INVALID")) m = L.t("পাসওয়ার্ড ভুল");
            else if (m.contains("PHONE_NUMBER_INVALID")) m = L.t("নম্বর সঠিক নয়");
            else if (m.contains("API_ID_INVALID")) { m = L.t("API ID/Hash ভুল"); new Prefs(this).put("apiId", 0); }
            else if (m.contains("FLOOD")) m = L.t("অনেকবার চেষ্টা হয়েছে, কিছুক্ষণ পরে আবার করুন");
            UI.toast(this, m);
        }
    }

    // ================================================================== main ui
    static final String[] TAB_ICON = {"home", "cloud", "gallery", "folder", "grid"};
    String[] TAB_NAME;
    LinearLayout[] navItems;

    void showMain() {
        boolean first = !mainShown;
        mainShown = true;
        if (first && Updater.due(this)) content_post(() -> Updater.check(this, false));
        TAB_NAME = new String[]{L.t("হোম"), L.t("ক্লাউড"), L.t("গ্যালারি"), L.t("ফোন"), L.t("টুলস")};
        root.removeAllViews(); overlays.clear();
        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        // floating pill navigation
        nav = UI.row(this);
        nav.setPadding(UI.dp(this, 6), UI.dp(this, 6), UI.dp(this, 6), UI.dp(this, 6));
        nav.setBackground(UI.round(Th.glass ? 0xEE1C2140 : Th.surface, UI.dp(this, 34)));
        nav.setElevation(UI.dp(this, 10));
        tabs = new Tab[]{new HomeTab(this), new CloudTab(this), new GalleryTab(this), new FilesTab(this), new ToolsTab(this)};
        navItems = new LinearLayout[5];
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout it = UI.row(this); it.setGravity(Gravity.CENTER);
            it.setMinimumHeight(UI.dp(this, 54));
            it.addView(new UI.IconView(this, TAB_ICON[i], Th.ink).scale(0.62f), UI.lp(UI.dp(this, 26), UI.dp(this, 26)));
            TextView t = UI.text(this, TAB_NAME[i], 14, Th.onAccent, Th.bold); t.setSingleLine(true);
            it.addView(t, UI.lpm(this, UI.WC, UI.WC, 7, 0, 0, 0));
            it.setOnClickListener(v -> select(idx));
            it.setContentDescription(TAB_NAME[i]);
            navItems[i] = it;
            nav.addView(it, UI.lp(UI.WC, UI.WC, 1));
        }
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        np.setMargins(UI.dp(this, 16), 0, UI.dp(this, 16), UI.dp(this, 12));
        root.addView(nav, np);
        cur = -1; select(0);
        if (locked) showLock();
        if (pendingShare != null) { handleShare(pendingShare); pendingShare = null; }
        new Thread(() -> { long chat = tg.storageChat();
            if (chat != 0 && new Prefs(this).l("lastSync", 0) == 0) { Cloud.sync(this, (f, s) -> {}); runOnUiThread(this::refreshAll); } }).start();
        Db.get(this).resetRunning();
        if (Db.get(this).pending() > 0) Worker.kick(this);
        Worker.schedule(this);
    }

    public void select(int i) {
        if (i == cur) { tabs[i].refresh(); return; }
        cur = i;
        content.removeAllViews();
        content.addView(tabs[i].get());
        tabs[i].refresh();
        for (int k = 0; k < 5; k++) {
            LinearLayout it = navItems[k]; boolean on = k == i;
            ((UI.IconView) it.getChildAt(0)).set(TAB_ICON[k], on ? Th.onAccent : Th.ink);
            it.getChildAt(1).setVisibility(on ? View.VISIBLE : View.GONE);
            it.setBackground(on ? UI.round(Th.a1, UI.dp(this, 28)) : null);
            it.setPadding(on ? UI.dp(this, 16) : 0, 0, on ? UI.dp(this, 18) : 0, 0);
            ((LinearLayout.LayoutParams) it.getLayoutParams()).weight = on ? 0 : 1;
        }
        nav.requestLayout();
    }

    /** Only the visible tab is refreshed; the others refresh when they are opened (select). */
    public void refreshAll() { if (tabs != null && cur >= 0 && tabs[cur].view != null) tabs[cur].refresh(); }
    public void rebuildAll() { recreate(); }
    void content_post(Runnable r) { new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { try { if (!isFinishing()) r.run(); } catch (Throwable t) { App.save(this, t); } }, 5000); }

    /** Full-screen overlay (tools, queue, pickers). Back closes it. */
    public void overlay(String title, View body) {
        LinearLayout l = UI.col(this);
        l.setBackground(UI.screenBg()); l.setClickable(true);
        LinearLayout bar = UI.row(this); bar.setPadding(UI.dp(this, 16), UI.dp(this, 14), UI.dp(this, 16), UI.dp(this, 10));
        View back = UI.darkBtn(this, "back", L.t("ফিরে যান")); back.setOnClickListener(v -> closeOverlay());
        bar.addView(back);
        TextView t = UI.title(this, title, 22); t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bar.addView(t, UI.lpm(this, 0, UI.WC, 14, 0, 0, 0)); ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        l.addView(bar);
        l.addView(body, UI.lp(UI.MP, 0, 1));
        overlays.add(l);
        l.setElevation(UI.dp(this, 30)); // above the floating nav (which has elevation 10)
        root.addView(l, new FrameLayout.LayoutParams(-1, -1));
        if (nav != null) nav.setVisibility(View.GONE);
    }
    public void closeAllOverlays() { while (!overlays.isEmpty() && !locked) closeOverlay(); }
    /** Language change: restart so every screen is built again in the new language. */
    public void restartApp() {
        Intent i = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        android.app.PendingIntent pi = android.app.PendingIntent.getActivity(this, 5, i, android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_CANCEL_CURRENT);
        ((android.app.AlarmManager) getSystemService(ALARM_SERVICE)).set(android.app.AlarmManager.RTC, System.currentTimeMillis() + 300, pi);
        finishAffinity(); Runtime.getRuntime().exit(0);
    }
    public void closeOverlay() {
        if (overlays.isEmpty()) return;
        View v = overlays.remove(overlays.size() - 1); root.removeView(v);
        if (overlays.isEmpty() && nav != null && mainShown) nav.setVisibility(View.VISIBLE);
        refreshAll();
    }

    @Override public void onBackPressed() {
        if (!overlays.isEmpty()) { if (!locked) closeOverlay(); return; }
        if (tabs != null && cur >= 0 && tabs[cur].back()) return;
        if (tabs != null && cur > 0) { select(0); return; }
        super.onBackPressed();
    }

    // ================================================================== app lock
    @Override protected void onPause() { super.onPause(); pausedAt = System.currentTimeMillis(); }
    @Override protected void onResume() {
        super.onResume();
        if (mainShown && !locked && !new Prefs(this).pin().isEmpty() && pausedAt > 0 && System.currentTimeMillis() - pausedAt > 30000) { locked = true; showLock(); }
        if (mainShown && cur >= 0) tabs[cur].refresh();
    }

    void showLock() {
        LinearLayout l = UI.col(this); l.setGravity(Gravity.CENTER);
        l.addView(new UI.Emblem(this), UI.lp(UI.dp(this, 72), UI.dp(this, 72)));
        TextView t = UI.title(this, L.t("পিন দিন"), 22); t.setGravity(Gravity.CENTER); l.addView(t, UI.lpm(this, UI.MP, UI.WC, 0, 16, 0, 10));
        final StringBuilder sb = new StringBuilder();
        TextView dots = UI.text(this, "○ ○ ○ ○", 26, Th.a1, Th.bold); dots.setGravity(Gravity.CENTER); l.addView(dots, UI.lpm(this, UI.MP, UI.WC, 0, 0, 0, 20));
        GridLayout g = new GridLayout(this); g.setColumnCount(3);
        String[] keys = {UI.bn(1), UI.bn(2), UI.bn(3), UI.bn(4), UI.bn(5), UI.bn(6), UI.bn(7), UI.bn(8), UI.bn(9), "", UI.bn(0), "⌫"};
        String pin = new Prefs(this).pin();
        final View[] me = new View[1];
        if (pin.isEmpty()) { locked = false; return; }
        for (int i = 0; i < 12; i++) {
            final String k = keys[i]; final int digit = i == 10 ? 0 : i + 1;
            TextView b = UI.text(this, k, 26, Th.ink, Th.bold); b.setGravity(Gravity.CENTER);
            if (!k.isEmpty()) b.setBackground(UI.ripple(UI.round(Th.surface, UI.dp(this, 36), UI.dp(this, 1), Th.line), UI.dp(this, 36)));
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(); p.width = UI.dp(this, 72); p.height = UI.dp(this, 72); p.setMargins(UI.dp(this, 10), UI.dp(this, 8), UI.dp(this, 10), UI.dp(this, 8));
            b.setOnClickListener(v -> {
                if (k.isEmpty()) return;
                if (k.equals("⌫")) { if (sb.length() > 0) sb.setLength(sb.length() - 1); }
                else if (sb.length() < 8) sb.append(digit);
                StringBuilder d = new StringBuilder(); for (int x = 0; x < Math.max(4, pin.length()); x++) d.append(x < sb.length() ? "● " : "○ ");
                dots.setText(d.toString().trim());
                if (sb.length() == pin.length()) {
                    if (sb.toString().equals(pin)) { locked = false; root.removeView(me[0]); overlays.remove(me[0]); }
                    else { sb.setLength(0); dots.setText("○ ○ ○ ○"); UI.toast(this, L.t("ভুল পিন")); }
                }
            });
            g.addView(b, p);
        }
        l.addView(g);
        l.setBackground(UI.screenBg()); l.setClickable(true);
        me[0] = l; overlays.add(l); l.setElevation(UI.dp(this, 40));
        root.addView(l, new FrameLayout.LayoutParams(-1, -1));
    }

    // ================================================================== share-in
    static boolean isShare(Intent i) { return i != null && (Intent.ACTION_SEND.equals(i.getAction()) || Intent.ACTION_SEND_MULTIPLE.equals(i.getAction())); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); if (isShare(i)) { if (mainShown) handleShare(i); else pendingShare = i; } }

    void handleShare(Intent i) {
        ArrayList<Uri> uris = new ArrayList<>();
        if (Intent.ACTION_SEND.equals(i.getAction())) { Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM); if (u != null) uris.add(u); }
        else { ArrayList<Uri> l = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM); if (l != null) uris.addAll(l); }
        if (uris.isEmpty()) { UI.toast(this, L.t("শেয়ার করার মতো ফাইল নেই")); return; }
        uploadUris(uris, "/শেয়ার করা");
    }

    /** Copies content:// files into the cache and queues them. */
    public void uploadUris(List<Uri> uris, String folder) {
        Dialog d = UI.progress(this, L.t("ফাইল প্রস্তুত হচ্ছে…")); d.show();
        new Thread(() -> {
            int n = 0;
            for (Uri u : uris) {
                try {
                    String name = "file_" + System.currentTimeMillis();
                    try (Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) { if (c != null && c.moveToFirst() && c.getString(0) != null) name = c.getString(0); }
                    File dir = new File(getCacheDir(), "share/" + System.nanoTime()); dir.mkdirs();
                    File f = new File(dir, name);
                    try (InputStream in = getContentResolver().openInputStream(u); OutputStream os = new FileOutputStream(f)) { byte[] b = new byte[1 << 16]; int k; while ((k = in.read(b)) > 0) os.write(b, 0, k); }
                    Db.get(this).enqueue(0, f.getAbsolutePath(), folder, name, f.length(), false, 0); n++;
                } catch (Exception ignored) {}
            }
            final int added = n;
            runOnUiThread(() -> { d.dismiss(); UI.toast(this, UI.bn(added) + L.t("টি ফাইল আপলোডের তালিকায়")); Worker.kick(this); refreshAll(); });
        }).start();
    }

    public void pickFiles(UI.StrCb folderCb) {
        pickCb = folderCb;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(i, REQ_PICK);
    }

    String pickFolder = "/";
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PICK && res == RESULT_OK && data != null) {
            ArrayList<Uri> l = new ArrayList<>();
            if (data.getClipData() != null) for (int i = 0; i < data.getClipData().getItemCount(); i++) l.add(data.getClipData().getItemAt(i).getUri());
            else if (data.getData() != null) l.add(data.getData());
            uploadUris(l, pickFolder);
        }
        if (req == REQ_DELETE && res == RESULT_OK && deleteCb != null) { deleteCb.run(); deleteCb = null; }
    }

    // ================================================================== permissions & open
    public boolean hasAllFiles() {
        if (Build.VERSION.SDK_INT >= 30) { try { return Environment.isExternalStorageManager(); } catch (Throwable t) { return false; } }
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }
    public void askAllFiles() {
        if (Build.VERSION.SDK_INT >= 30) {
            try { startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()))); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
        } else requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_PERM);
    }
    public boolean hasMedia() {
        if (Build.VERSION.SDK_INT >= 33) return checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED || hasAllFiles();
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }
    public void askMedia() {
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO}, REQ_PERM);
        else requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_PERM);
    }
    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) { super.onRequestPermissionsResult(r, p, g); refreshAll(); }

    public void openLocal(File f) {
        String m = Cloud.mime(f.getName());
        if (m.startsWith("image") && !m.contains("svg")) { startActivity(new Intent(this, ViewerActivity.class).putExtra("path", f.getAbsolutePath()).putExtra("name", f.getName())); return; }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(ShareProvider.uri(f), m).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, L.t("খুলুন")));
        } catch (Exception e) { UI.toast(this, L.t("এই ফাইল খোলার অ্যাপ নেই")); }
    }
    public void shareLocal(List<File> fs) {
        ArrayList<Uri> us = new ArrayList<>(); for (File f : fs) us.add(ShareProvider.uri(f));
        Intent i = us.size() == 1 ? new Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, us.get(0)).setType(Cloud.mime(fs.get(0).getName()))
                : new Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, us).setType("*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(i, L.t("শেয়ার করুন")));
    }

    /** Download a cloud file to the cache with a progress sheet, then run done with the file. */
    public void fetchThen(Db.F f, java.util.function.Consumer<File> done) {
        File dest = new File(Cloud.tmpDir(this, "open"), f.grp + "/" + f.name);
        if (dest.exists() && dest.length() > 0 && (f.enc || dest.length() == f.size)) { done.accept(dest); return; }
        LinearLayout l = UI.col(this);
        l.addView(UI.title(this, f.name, 16));
        TextView st = UI.text(this, L.t("শুরু হচ্ছে…"), 13.5f, Th.sub, null); l.addView(st, UI.lpm(this, UI.MP, UI.WC, 0, 6, 0, 10));
        UI.Bar bar = new UI.Bar(this); l.addView(bar, UI.lp(UI.MP, UI.dp(this, 8)));
        final boolean[] cancel = {false};
        LinearLayout c = UI.btn(this, null, L.t("লুকান"), 2); l.addView(c, UI.lpm(this, UI.WC, UI.WC, 0, 14, 0, 0));
        Dialog d = UI.sheet(this, l); d.show();
        c.setOnClickListener(v -> { cancel[0] = true; d.dismiss(); });
        new Thread(() -> {
            String err = Cloud.fetch(this, f, dest, (p, s) -> runOnUiThread(() -> { bar.set(p); st.setText(s + "  " + UI.bn(Math.round(p * 100)) + "%"); }));
            runOnUiThread(() -> { if (d.isShowing()) d.dismiss(); if (err != null) UI.toast(this, err); else if (!cancel[0]) done.accept(dest); });
        }).start();
    }
}
