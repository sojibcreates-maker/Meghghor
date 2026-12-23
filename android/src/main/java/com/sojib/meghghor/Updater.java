package com.sojib.meghghor;

import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Self-update from GitHub Releases (sojibcreates-maker/Meghghor).
 * Looks for the newest release that carries an .apk, compares its tag (android-v2.3) with this build,
 * downloads the APK into the app's own folder and hands it to the system installer.
 * Every release must be signed with the same key, or Android refuses the update.
 */
public class Updater {
    public static final String OWNER = "sojibcreates-maker", REPO = "Meghghor";
    public static final String API = "https://api.github.com/repos/" + OWNER + "/" + REPO + "/releases?per_page=15";
    public static final String PAGE = "https://github.com/" + OWNER + "/" + REPO + "/releases";
    static final Handler ui = new Handler(Looper.getMainLooper());

    public static class Rel { String tag, version, notes, apk, url; long size; }

    static int[] ver(String s) {
        Matcher m = Pattern.compile("\\d+").matcher(s == null ? "" : s); int[] r = new int[4]; int i = 0;
        while (m.find() && i < 4) { try { r[i++] = Integer.parseInt(m.group()); } catch (Exception e) { i++; } }
        return r;
    }
    public static boolean newer(String remote, String local) {
        int[] a = ver(remote), b = ver(local);
        for (int i = 0; i < 4; i++) if (a[i] != b[i]) return a[i] > b[i];
        return false;
    }
    public static String current(android.content.Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception e) { return "0"; }
    }

    static Rel latest() throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(API).openConnection();
        h.setConnectTimeout(15000); h.setReadTimeout(15000);
        h.setRequestProperty("Accept", "application/vnd.github+json"); h.setRequestProperty("User-Agent", "Meghghor-Android");
        if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"))) { String ln; while ((ln = r.readLine()) != null) sb.append(ln); }
        JSONArray arr = new JSONArray(sb.toString());
        for (int i = 0; i < arr.length(); i++) {
            JSONObject j = arr.getJSONObject(i);
            if (j.optBoolean("draft") || j.optBoolean("prerelease")) continue;
            JSONArray as = j.optJSONArray("assets"); if (as == null) continue;
            for (int k = 0; k < as.length(); k++) {
                JSONObject a = as.getJSONObject(k);
                if (a.optString("name").toLowerCase().endsWith(".apk")) {
                    Rel r = new Rel(); r.tag = j.optString("tag_name"); r.notes = j.optString("body", "").trim(); r.url = j.optString("html_url", PAGE);
                    int[] v = ver(r.tag); r.version = v[0] + "." + v[1] + (v[2] > 0 ? "." + v[2] : "");
                    r.apk = a.optString("browser_download_url"); r.size = a.optLong("size");
                    return r;
                }
            }
        }
        return null;
    }

    /** Once a day on start (if allowed); manual = from Settings / Developer page. */
    public static boolean due(MainActivity a) {
        Prefs p = new Prefs(a);
        return p.b("autoUpdate", true) && System.currentTimeMillis() - p.l("updChecked", 0) > 20L * 3600 * 1000;
    }

    public static void check(MainActivity a, boolean manual) {
        if (manual) UI.toast(a, L.t("নতুন সংস্করণ খোঁজা হচ্ছে…"));
        new Thread(() -> {
            Rel r = null; String err = null;
            try { r = latest(); new Prefs(a).put("updChecked", System.currentTimeMillis()); } catch (Throwable t) { err = t.toString(); }
            final Rel rel = r; final String e = err;
            ui.post(() -> {
                if (a.isFinishing()) return;
                if (e != null) { if (manual) UI.toast(a, L.t("আপডেট দেখা যায়নি। ইন্টারনেট দেখুন।")); return; }
                String cur = current(a);
                if (rel != null && newer(rel.tag, cur)) {
                    Prefs p = new Prefs(a);
                    if (manual || !rel.tag.equals(p.s("skipVer", ""))) offer(a, rel, cur, manual);
                } else if (manual) UI.toast(a, L.t("আপনি সর্বশেষ সংস্করণ ব্যবহার করছেন ✓"));
            });
        }, "update-check").start();
    }

    static void offer(MainActivity a, Rel r, String cur, boolean manual) {
        LinearLayout l = UI.col(a);
        l.addView(UI.text(a, L.t("নতুন সংস্করণ ") + r.version + L.t(" এসেছে"), 19, Th.ink, Th.bold));
        l.addView(UI.text(a, L.t("আপনার সংস্করণ ") + cur + (r.size > 0 ? " · " + UI.size(r.size) : ""), 13.5f, Th.sub, null), UI.lpm(a, UI.MP, UI.WC, 0, 4, 0, 10));
        if (!r.notes.isEmpty()) {
            TextView n = UI.text(a, r.notes.replace("**", "").replace("## ", "").replace("# ", ""), 13.5f, Th.ink, null);
            n.setPadding(UI.dp(a, 14), UI.dp(a, 12), UI.dp(a, 14), UI.dp(a, 12)); n.setBackground(UI.round(Th.surface2, UI.dp(a, 16)));
            n.setMaxLines(12);
            l.addView(n, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 12));
        }
        ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal); pb.setMax(1000); pb.setVisibility(android.view.View.GONE);
        l.addView(pb, UI.lpm(a, UI.MP, UI.dp(a, 8), 0, 0, 0, 8));
        TextView msg = UI.text(a, "", 13.5f, Th.sub, null); msg.setVisibility(android.view.View.GONE); l.addView(msg, UI.lpm(a, UI.MP, UI.WC, 0, 0, 0, 10));
        LinearLayout row = UI.row(a); row.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        LinearLayout later = UI.btn(a, null, L.t("পরে"), 2);
        later.setOnClickListener(v -> { if (!manual) new Prefs(a).put("skipVer", r.tag); d[0].dismiss(); });
        LinearLayout go = UI.btn(a, "download", L.t("এখনই আপডেট"), 0);
        go.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
                UI.toast(a, L.t("“এই উৎস থেকে অনুমতি দিন” চালু করে ফিরে এসে আবার চাপুন"));
                try { a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()))); } catch (Exception ignored) {}
                return;
            }
            go.setEnabled(false); go.setAlpha(0.5f); pb.setVisibility(android.view.View.VISIBLE); msg.setVisibility(android.view.View.VISIBLE); msg.setText(L.t("ডাউনলোড হচ্ছে…"));
            download(a, r, (done, total) -> ui.post(() -> { if (total > 0) pb.setProgress((int) (1000L * done / total)); }),
                    (file, err) -> ui.post(() -> {
                        if (err != null) { msg.setText("✕ " + err); go.setEnabled(true); go.setAlpha(1f); return; }
                        msg.setText(L.t("ইনস্টলার খুলছে… “আপডেট” চাপুন।")); d[0].dismiss(); install(a, file);
                    }));
        });
        row.addView(later); row.addView(go, UI.lpm(a, UI.WC, UI.WC, UI.dp(a, 10), 0, 0, 0));
        l.addView(row);
        d[0] = UI.sheet(a, l); d[0].show();
    }

    interface Prog { void on(long done, long total); }
    interface Done { void on(File f, String err); }

    static void download(MainActivity a, Rel r, Prog prog, Done done) {
        new Thread(() -> {
            File dir = new File(a.getExternalFilesDir(null), "update"); dir.mkdirs();
            for (File old : dir.listFiles() == null ? new File[0] : dir.listFiles()) old.delete();
            File out = new File(dir, "Meghghor-" + r.version + ".apk");
            try {
                HttpURLConnection h = (HttpURLConnection) new URL(r.apk).openConnection();
                h.setInstanceFollowRedirects(true); h.setConnectTimeout(20000); h.setReadTimeout(30000); h.setRequestProperty("User-Agent", "Meghghor-Android");
                long total = h.getContentLengthLong(); if (total <= 0) total = r.size;
                try (InputStream in = new BufferedInputStream(h.getInputStream()); OutputStream os = new FileOutputStream(out)) {
                    byte[] b = new byte[1 << 16]; int n; long d = 0, last = 0;
                    while ((n = in.read(b)) > 0) { os.write(b, 0, n); d += n; if (d - last > 256 * 1024) { last = d; prog.on(d, total); } }
                    prog.on(d, total);
                }
                if (r.size > 0 && out.length() != r.size) throw new IOException(L.t("ডাউনলোড অসম্পূর্ণ"));
                done.on(out, null);
            } catch (Throwable t) { out.delete(); done.on(null, t.getMessage() == null ? t.toString() : t.getMessage()); }
        }, "update-download").start();
    }

    static void install(MainActivity a, File apk) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(ShareProvider.uri(apk), "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable t) {
            UI.toast(a, L.t("ইনস্টলার খোলা যায়নি। রিলিজ পেজ থেকে নামান।"));
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PAGE)));
        }
    }
}
