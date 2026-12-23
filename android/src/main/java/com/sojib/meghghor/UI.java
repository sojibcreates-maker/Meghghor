package com.sojib.meghghor;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.*;
import java.util.Locale;

/** View helpers: glass cards, gradient buttons, toggles, dialogs. */
public class UI {
    public interface IntCb { void on(int v); }
    public interface BoolCb { void on(boolean v); }
    public interface StrCb { void on(String v); }

    public static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    /** A white grouped card: rows separated by hairlines, like iOS settings. */
    public static LinearLayout group(Context c) {
        LinearLayout l = col(c);
        l.setBackground(round(Th.surface, dp(c, 26)));
        l.setPadding(dp(c, 8), dp(c, 6), dp(c, 8), dp(c, 6));
        return l;
    }
    public static void addRow(LinearLayout group, View row) {
        Context c = group.getContext();
        if (group.getChildCount() > 0) { View d = new View(c); d.setBackgroundColor(Th.line); LinearLayout.LayoutParams p = lp(MP, Math.max(1, dp(c, 1))); p.leftMargin = dp(c, 64); p.rightMargin = dp(c, 8); group.addView(d, p); }
        group.addView(row);
    }

    /** Black round icon button (top bars). */
    public static View darkBtn(Context c, String icon, String desc) {
        IconView v = new IconView(c, icon, Th.onAccent); v.scale(0.42f);
        v.setBackground(ripple(round(Th.a1, dp(c, 24)), dp(c, 24)));
        v.setContentDescription(desc); v.setClickable(true); v.setFocusable(true);
        v.pref(dp(c, 46)); v.setLayoutParams(lp(dp(c, 46), dp(c, 46)));
        return v;
    }

    public static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }
    public static final int MP = ViewGroup.LayoutParams.MATCH_PARENT, WC = ViewGroup.LayoutParams.WRAP_CONTENT;

    public static GradientDrawable round(int color, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(r); return g; }
    public static GradientDrawable round(int color, float r, int sw, int sc) { GradientDrawable g = round(color, r); g.setStroke(sw, sc); return g; }
    public static GradientDrawable grad(int a, int b, float r) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a, b}); g.setCornerRadius(r); return g;
    }
    public static Drawable ripple(Drawable bg, float r) {
        return new RippleDrawable(ColorStateList.valueOf(Th.alpha(Th.a1, 0.22f)), bg, round(0xFFFFFFFF, r));
    }
    public static Drawable screenBg() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, Th.glass
                ? new int[]{0xFF101830, 0xFF2B2152, 0xFF0E2A44} : new int[]{Th.bg, Th.bg, Th.bg2});
        return g;
    }

    public static TextView text(Context c, String s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); t.setTextColor(color);
        t.setTypeface(tf == null ? Th.body : tf);
        t.setLineSpacing(0, 1.18f);
        return t;
    }
    public static TextView title(Context c, String s, float sp) { return text(c, s, sp, Th.ink, Th.bold); }

    public static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
    public static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    public static LinearLayout.LayoutParams lp(int w, int h, float wt) { return new LinearLayout.LayoutParams(w, h, wt); }
    public static LinearLayout.LayoutParams lpm(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b)); return p;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(round(Th.surface, dp(c, 26)));
        l.setElevation(dp(c, 0.5f));
        int p = dp(c, 16); l.setPadding(p, p, p, p);
        return l;
    }
    public static void addCard(LinearLayout parent, View card) { parent.addView(card, lpm(parent.getContext(), MP, WC, 0, 0, 0, 12)); }

    /** style 0 = gradient, 1 = tonal, 2 = outlined, 3 = danger tonal */
    public static LinearLayout btn(Context c, String icon, String label, int style) {
        LinearLayout b = row(c);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(c, 48));
        b.setPadding(dp(c, 14), dp(c, 6), dp(c, 16), dp(c, 6));
        int fg; Drawable bg; float r = dp(c, 24);
        if (style == 0) { bg = round(Th.a1, r); fg = Th.onAccent; }
        else if (style == 1) { bg = round(Th.surface2, r); fg = Th.ink; }
        else if (style == 3) { bg = round(Th.alpha(Th.err, 0.13f), r); fg = Th.err; }
        else { bg = round(0x00000000, r, dp(c, 1), Th.line); fg = Th.ink; }
        b.setBackground(ripple(bg, r));
        if (icon != null) b.addView(new IconView(c, icon, fg), lp(dp(c, 20), dp(c, 20)));
        if (label != null) {
            TextView t = text(c, label, 14.5f, fg, Th.bold); t.setSingleLine(true);
            LinearLayout.LayoutParams p = lp(WC, WC); p.leftMargin = icon == null ? 0 : dp(c, 7);
            b.addView(t, p);
        }
        b.setContentDescription(label);
        b.setClickable(true); b.setFocusable(true);
        return b;
    }

    public static View iconBtn(Context c, String icon, String desc, int color) {
        IconView v = new IconView(c, icon, color); v.scale(0.42f);
        v.setBackground(ripple(round(Th.alpha(color, 0.10f), dp(c, 22)), dp(c, 22)));
        v.setContentDescription(desc); v.setClickable(true); v.setFocusable(true);
        v.pref(dp(c, 44)); v.setLayoutParams(lp(dp(c, 44), dp(c, 44)));
        return v;
    }

    /** Round coloured badge with an icon, used in lists. */
    public static View badge(Context c, String icon, int color, int size) {
        IconView v = new IconView(c, icon, color); v.scale(0.48f);
        v.setBackground(round(color == Th.a1 || color == Th.ink ? Th.surface2 : Th.alpha(color, Th.dark ? 0.18f : 0.10f), dp(c, size / 2f)));
        v.pref(dp(c, size)); v.setLayoutParams(lp(dp(c, size), dp(c, size)));
        return v;
    }

    public static HorizontalScrollView segmented(Context c, String[] opts, int sel, IntCb cb) {
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = row(c);
        r.setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
        r.setBackground(round(Th.surface2, dp(c, 24)));
        final TextView[] tv = new TextView[opts.length];
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            TextView t = text(c, opts[i], 14, Th.sub, Th.bold);
            t.setGravity(Gravity.CENTER); t.setMinHeight(dp(c, 40)); t.setPadding(dp(c, 14), 0, dp(c, 14), 0); t.setSingleLine(true);
            tv[i] = t;
            t.setOnClickListener(v -> { paintSeg(c, tv, idx); cb.on(idx); });
            r.addView(t, lp(WC, WC));
        }
        paintSeg(c, tv, sel);
        hs.addView(r);
        return hs;
    }
    static void paintSeg(Context c, TextView[] tv, int sel) {
        for (int i = 0; i < tv.length; i++) {
            boolean on = i == sel;
            tv[i].setTextColor(on ? Th.onAccent : Th.sub);
            tv[i].setBackground(on ? round(Th.a1, dp(c, 20)) : null);
        }
    }

    public static LinearLayout switchRow(Context c, String icon, String title, String subTxt, boolean on, BoolCb cb) {
        LinearLayout r = row(c);
        r.setMinimumHeight(dp(c, 66)); r.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        if (icon != null) { View b = badge(c, icon, Th.a1, 44); r.addView(b); ((LinearLayout.LayoutParams) b.getLayoutParams()).rightMargin = dp(c, 12); }
        LinearLayout tc = col(c);
        tc.addView(text(c, title, 15.5f, Th.ink, Th.bold));
        if (subTxt != null) tc.addView(text(c, subTxt, 12.5f, Th.sub, null));
        r.addView(tc, lp(0, WC, 1));
        final Toggle t = new Toggle(c, on);
        r.addView(t, lp(dp(c, 50), dp(c, 30)));
        r.setOnClickListener(v -> { t.set(!t.on); cb.on(t.on); });
        r.setContentDescription(title);
        return r;
    }

    /** Tappable settings / menu row with icon, title, subtitle and chevron. */
    public static LinearLayout navRow(Context c, String icon, int color, String title, String subTxt, View.OnClickListener l) {
        LinearLayout r = row(c);
        r.setMinimumHeight(dp(c, 66)); r.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        View b = badge(c, icon, color, 44); r.addView(b); ((LinearLayout.LayoutParams) b.getLayoutParams()).rightMargin = dp(c, 12);
        LinearLayout tc = col(c);
        tc.addView(text(c, title, 15.5f, Th.ink, Th.bold));
        if (subTxt != null) { TextView s = text(c, subTxt, 12.5f, Th.sub, null); tc.addView(s); }
        r.addView(tc, lp(0, WC, 1));
        r.addView(new IconView(c, "next", Th.sub).scale(0.4f), lp(dp(c, 24), dp(c, 24)));
        r.setBackground(ripple(round(0, dp(c, 18)), dp(c, 18)));
        r.setOnClickListener(l);
        return r;
    }

    public static EditText input(Context c, String hint, int type) {
        EditText e = new EditText(c);
        e.setHint(hint); e.setTextColor(Th.ink); e.setHintTextColor(Th.sub); e.setTypeface(Th.body);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16); e.setSingleLine(true); e.setInputType(type);
        e.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        e.setBackground(round(Th.surface2, dp(c, 16), dp(c, 1), Th.line));
        e.setMinHeight(dp(c, 52));
        return e;
    }

    public static TextView sectionHead(Context c, String s) {
        TextView t = text(c, s, 13.5f, Th.a1, Th.bold);
        t.setPadding(dp(c, 4), dp(c, 10), 0, dp(c, 6));
        return t;
    }
    public static TextView chip(Context c, String s, boolean on) {
        TextView t = text(c, s, 13, on ? Th.onAccent : Th.ink, Th.bold);
        t.setPadding(dp(c, 14), dp(c, 6), dp(c, 14), dp(c, 6));
        t.setBackground(on ? round(Th.a1, dp(c, 20)) : round(Th.surface, dp(c, 20), dp(c, 1), Th.line));
        t.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8));
        return t;
    }

    public static void toast(Context c, String s) { Toast.makeText(c.getApplicationContext(), s, Toast.LENGTH_SHORT).show(); }

    // ------------------------------------------------------------------ dialogs
    public static Dialog sheet(Context c, View content) {
        Dialog d = new Dialog(c);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(c);
        LinearLayout box = col(c);
        int p = dp(c, 20); box.setPadding(p, p, p, p);
        box.setBackground(round(Th.glass ? 0xFF1C2140 : Th.surface, dp(c, 26)));
        box.addView(content);
        sv.addView(box);
        d.setContentView(sv);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setLayout((int) (c.getResources().getDisplayMetrics().widthPixels * 0.92f), WC);
        }
        return d;
    }

    public static void confirm(Context c, String title, String msg, String yes, boolean danger, Runnable ok) {
        LinearLayout l = col(c);
        l.addView(title(c, title, 19));
        if (msg != null) l.addView(text(c, msg, 14.5f, Th.sub, null), lpm(c, MP, WC, 0, 8, 0, 16));
        LinearLayout r = row(c); r.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        LinearLayout no = btn(c, null, L.t("বাতিল"), 2); no.setOnClickListener(v -> d[0].dismiss());
        LinearLayout y = btn(c, null, yes, danger ? 3 : 0); y.setOnClickListener(v -> { d[0].dismiss(); ok.run(); });
        r.addView(no); r.addView(y, lpm(c, WC, WC, 10, 0, 0, 0));
        l.addView(r);
        d[0] = sheet(c, l); d[0].show();
    }

    public static void prompt(Context c, String title, String hint, String value, boolean password, StrCb ok) {
        LinearLayout l = col(c);
        l.addView(title(c, title, 19));
        EditText e = input(c, hint, password ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD : InputType.TYPE_CLASS_TEXT);
        if (value != null) { e.setText(value); e.setSelection(value.length()); }
        l.addView(e, lpm(c, MP, WC, 0, 14, 0, 16));
        LinearLayout r = row(c); r.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        LinearLayout no = btn(c, null, L.t("বাতিল"), 2); no.setOnClickListener(v -> d[0].dismiss());
        LinearLayout y = btn(c, null, L.t("ঠিক আছে"), 0); y.setOnClickListener(v -> { d[0].dismiss(); ok.on(e.getText().toString().trim()); });
        r.addView(no); r.addView(y, lpm(c, WC, WC, 10, 0, 0, 0));
        l.addView(r);
        d[0] = sheet(c, l); d[0].show();
        e.requestFocus();
    }

    /** Action menu: icons + labels, returns index. */
    public static void menu(Context c, String title, String[] icons, String[] labels, IntCb cb) {
        LinearLayout l = col(c);
        if (title != null) { TextView t = title(c, title, 17); t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE); l.addView(t, lpm(c, MP, WC, 4, 0, 0, 10)); }
        final Dialog[] d = new Dialog[1];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean danger = "trash".equals(icons[i]);
            LinearLayout r = row(c);
            r.setMinimumHeight(dp(c, 52)); r.setPadding(dp(c, 8), 0, dp(c, 8), 0);
            r.addView(badge(c, icons[i], danger ? Th.err : Th.a1, 36));
            TextView t = text(c, labels[i], 15.5f, danger ? Th.err : Th.ink, Th.bold);
            r.addView(t, lpm(c, 0, WC, 14, 0, 0, 0)); ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
            r.setBackground(ripple(round(0, dp(c, 14)), dp(c, 14)));
            r.setOnClickListener(v -> { d[0].dismiss(); cb.on(idx); });
            l.addView(r);
        }
        d[0] = sheet(c, l); d[0].show();
    }

    public static Dialog progress(Context c, String msg) {
        LinearLayout l = row(c);
        ProgressBar pb = new ProgressBar(c); pb.setIndeterminateTintList(ColorStateList.valueOf(Th.a1));
        l.addView(pb, lp(dp(c, 40), dp(c, 40)));
        l.addView(text(c, msg, 15, Th.ink, Th.bold), lpm(c, WC, WC, 16, 0, 0, 0));
        Dialog d = sheet(c, l); d.setCancelable(false); return d;
    }

    // ------------------------------------------------------------------ format
    public static String size(long b) {
        if (b < 1024) return b + " B";
        double k = b / 1024.0; if (k < 1024) return String.format(Locale.US, "%.0f KB", k);
        double m = k / 1024; if (m < 1024) return String.format(Locale.US, "%.1f MB", m);
        return String.format(Locale.US, "%.2f GB", m / 1024);
    }
    static final String[] BN = {"০", "১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯"};
    public static String bn(String s) { if (L.en) return s; StringBuilder b = new StringBuilder(); for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? BN[ch - '0'] : String.valueOf(ch)); return b.toString(); }
    public static String bn(long n) { return bn(String.valueOf(n)); }
    static final String[] MON = {L.t("জানুয়ারি"), L.t("ফেব্রুয়ারি"), L.t("মার্চ"), L.t("এপ্রিল"), L.t("মে"), L.t("জুন"), L.t("জুলাই"), L.t("আগস্ট"), L.t("সেপ্টেম্বর"), L.t("অক্টোবর"), L.t("নভেম্বর"), L.t("ডিসেম্বর")};
    static final String[] MON_EN = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
    static String mon(int i) { return L.en ? MON_EN[i] : MON[i]; }
    /** Month name for cloud folder paths: always Bangla so every phone files photos the same way. */
    public static String monthData(long ms) { java.util.Calendar k = java.util.Calendar.getInstance(); k.setTimeInMillis(ms);
        StringBuilder y = new StringBuilder(); for (char ch : String.valueOf(k.get(java.util.Calendar.YEAR)).toCharArray()) y.append(BN[ch - '0']);
        return MON[k.get(java.util.Calendar.MONTH)] + " " + y; }
    public static String month(long ms) { java.util.Calendar k = java.util.Calendar.getInstance(); k.setTimeInMillis(ms); return mon(k.get(java.util.Calendar.MONTH)) + " " + bn(k.get(java.util.Calendar.YEAR)); }
    public static String date(long ms) { java.util.Calendar k = java.util.Calendar.getInstance(); k.setTimeInMillis(ms);
        return bn(k.get(java.util.Calendar.DAY_OF_MONTH)) + " " + mon(k.get(java.util.Calendar.MONTH)) + " " + bn(k.get(java.util.Calendar.YEAR)); }
    public static String ago(long ms) {
        if (ms <= 0) return L.t("কখনো না");
        long d = (System.currentTimeMillis() - ms) / 60000;
        if (d < 1) return L.t("এইমাত্র"); if (d < 60) return bn(d) + L.t(" মিনিট আগে");
        if (d < 1440) return bn(d / 60) + L.t(" ঘণ্টা আগে"); return bn(d / 1440) + L.t(" দিন আগে");
    }

    // ------------------------------------------------------------------ views
    public static class IconView extends View {
        String name; int color; float scale = 0.6f; int pref;
        public IconView(Context c, String name, int color) { super(c); this.name = name; this.color = color; pref = dp(c, 24); }
        public IconView pref(int px) { pref = px; requestLayout(); return this; }
        // Without this an icon given WRAP_CONTENT grows to fill the whole screen.
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(resolveSize(pref, w), resolveSize(pref, h)); }
        public IconView scale(float s) { scale = s; invalidate(); return this; }
        public void set(String n, int col) { name = n; color = col; invalidate(); }
        @Override protected void onDraw(Canvas c) { Icons.draw(c, name, getWidth() / 2f, getHeight() / 2f, Math.min(getWidth(), getHeight()) * scale, color); }
    }

    public static class Toggle extends View {
        boolean on; float anim; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        public Toggle(Context c, boolean on) { super(c); this.on = on; anim = on ? 1 : 0; }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(resolveSize(dp(getContext(), 50), w), resolveSize(dp(getContext(), 30), h)); }
        public void set(boolean v) { on = v; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float target = on ? 1 : 0; anim += (target - anim) * 0.35f; if (Math.abs(target - anim) > 0.01f) postInvalidateOnAnimation(); else anim = target;
            float w = getWidth(), h = getHeight(), r = h / 2;
            p.setShader(null); p.setColor(blend(Th.dark ? 0xFF3A3F48 : 0xFFDDE0E5, Th.dark ? 0xFF22C55E : 0xFF111318, anim));
            c.drawRoundRect(new RectF(0, 0, w, h), r, r, p); p.setShader(null);
            p.setColor(0xFFFFFFFF);
            float x = r + (w - 2 * r) * anim; c.drawCircle(x, r, r * 0.72f, p);
        }
    }

    /** Thin gradient progress bar. */
    public static class Bar extends View {
        float v; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); int color = 0;
        public Bar(Context c) { super(c); }
        public void set(float f) { v = Math.max(0, Math.min(1, f)); invalidate(); }
        public void color(int col) { color = col; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setShader(null); p.setColor(Th.surface2); c.drawRoundRect(new RectF(0, 0, w, h), h / 2, h / 2, p);
            if (v > 0) {
                if (color != 0) p.setColor(color); else p.setShader(new LinearGradient(0, 0, w, 0, Th.a1, Th.a2, Shader.TileMode.CLAMP));
                c.drawRoundRect(new RectF(0, 0, Math.max(h, w * v), h), h / 2, h / 2, p);
            }
        }
    }

    /** Storage ring with a big label in the middle. */
    public static class Ring extends View {
        float v; String big = "", small = ""; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        public Ring(Context c) { super(c); }
        public void set(float f, String b, String s) { v = f; big = b; small = s; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()), cx = getWidth() / 2f, cy = getHeight() / 2f, sw = s * 0.09f;
            RectF r = new RectF(cx - s / 2 + sw, cy - s / 2 + sw, cx + s / 2 - sw, cy + s / 2 - sw);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setStrokeCap(Paint.Cap.ROUND); p.setShader(null);
            p.setColor(Th.alpha(Th.ink, 0.1f)); c.drawArc(r, 0, 360, false, p);
            p.setShader(new SweepGradient(cx, cy, new int[]{Th.a1, Th.a2, Th.a1}, null));
            c.save(); c.rotate(-90, cx, cy); c.drawArc(r, 0, 360 * Math.max(0.01f, Math.min(1, v)), false, p); c.restore();
            p.setShader(null); p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER);
            p.setColor(Th.ink); p.setTypeface(Th.bold); p.setTextSize(s * 0.17f); c.drawText(big, cx, cy + s * 0.03f, p);
            p.setColor(Th.sub); p.setTypeface(Th.body); p.setTextSize(s * 0.085f); c.drawText(small, cx, cy + s * 0.15f, p);
        }
    }

    /** App emblem: a cloud with a house roof, gradient. */
    public static class Emblem extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        public Emblem(Context c) { super(c); setContentDescription(L.t("মেঘঘর")); }
        @Override protected void onDraw(Canvas c) { drawEmblem(c, getWidth(), getHeight(), p); }
    }
    public static void drawEmblem(Canvas c, float w, float h, Paint p) {
        float s = Math.min(w, h), cx = w / 2f, cy = h / 2f;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2, 0xFF2E323B, 0xFF0D0E11, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2), s * 0.28f, s * 0.28f, p);
        p.setShader(null); p.setColor(0xFFFFFFFF);
        Path path = new Path(); float hh = s * 0.36f;
        Icons.cloud(path, cx, cy + s * 0.06f, hh); c.drawPath(path, p);
        p.setColor(0xFF15171C); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.05f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        Path roof = new Path();
        roof.moveTo(cx - s * 0.13f, cy + s * 0.08f); roof.lineTo(cx, cy - s * 0.04f); roof.lineTo(cx + s * 0.13f, cy + s * 0.08f);
        roof.moveTo(cx - s * 0.09f, cy + s * 0.05f); roof.lineTo(cx - s * 0.09f, cy + s * 0.17f); roof.lineTo(cx + s * 0.09f, cy + s * 0.17f); roof.lineTo(cx + s * 0.09f, cy + s * 0.05f);
        c.drawPath(roof, p);
        p.setStyle(Paint.Style.FILL);
    }
}
