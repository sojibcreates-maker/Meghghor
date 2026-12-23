package com.sojib.meghghor;

import android.content.Context;
import android.graphics.*;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;

/** Welcome slideshow shown when the app opens (first launch, or every launch if chosen in settings). */
public class Intro {
    static final String[][] BN = {
            {"মেঘঘরে স্বাগতম", "আপনার নিজের Telegram-এ আনলিমিটেড, ফ্রি ক্লাউড। কোনো সার্ভার নেই, কোনো বিজ্ঞাপন নেই।"},
            {"নিজে থেকে ব্যাকআপ", "ক্যামেরা, WhatsApp, ডাউনলোড; যে ফোল্ডার চান বেছে নিন। নতুন ছবি নিজেই ক্লাউডে চলে যাবে।"},
            {"প্রাইভেট ভল্ট", "AES-256 এনক্রিপশন আর পিন লক। আপনার পাসওয়ার্ড ছাড়া কেউ খুলতে পারবে না।"},
            {"মেঘ AI", "শুধু এই অ্যাপের জন্য তৈরি সহকারী। ফাইল খোঁজা, জায়গা খালি করা, সব কিছু এক কথায়।"},
            {"ফোন থাকবে হালকা", "ব্যাকআপ হওয়া ছবি সরান, ডুপ্লিকেট মুছুন, বড় ফাইল খুঁজুন। সব এক জায়গায়।"}};
    static final String[][] EN = {
            {"Welcome to Meghghor", "Unlimited, free cloud in your own Telegram. No servers, no ads."},
            {"Backup on autopilot", "Camera, WhatsApp, Downloads: pick any folder and new photos go to the cloud by themselves."},
            {"Private Vault", "AES-256 encryption and PIN lock. Nobody opens your files without your password."},
            {"Megh AI", "An assistant made only for this app. Find files, free up space, all in one sentence."},
            {"Keep your phone light", "Remove backed-up photos, delete duplicates, find big files. All in one place."}};
    static final String[] ICON = {"cloud", "shield", "lock", "ai", "broom"};
    static final int[][] GRAD = {{0xFF15171C, 0xFF3A3F4B}, {0xFF0F2A6B, 0xFF3B82F6}, {0xFF1F1147, 0xFF7C3AED}, {0xFF0E1330, 0xFF6366F1}, {0xFF0D3B1F, 0xFF22C55E}};

    public static boolean due(Context c) { Prefs p = new Prefs(c); return !p.b("introDone", false) || p.b("introAlways", false); }

    public static void show(MainActivity a, Runnable done) {
        FrameLayout root = a.root; root.removeAllViews();
        final int[] page = {0};
        LinearLayout l = UI.col(a); l.setGravity(Gravity.CENTER_HORIZONTAL);
        int pd = UI.dp(a, 24); l.setPadding(pd, UI.dp(a, 16), pd, UI.dp(a, 24));

        LinearLayout top = UI.row(a);
        HorizontalScrollView lang = UI.segmented(a, new String[]{"বাংলা", "English"}, L.en ? 1 : 0, i -> {
            new Prefs(a).put("lang", i == 1 ? "en" : "bn"); L.load(a); show(a, done); });
        top.addView(lang);
        View sp = new View(a); top.addView(sp, UI.lp(0, 1, 1));
        TextView skip = UI.text(a, L.en ? "Skip" : "এড়িয়ে যান", 15, Th.sub, Th.bold); skip.setPadding(UI.dp(a, 12), UI.dp(a, 10), UI.dp(a, 4), UI.dp(a, 10));
        top.addView(skip);
        l.addView(top, UI.lp(UI.MP, UI.WC));

        l.addView(new View(a), UI.lp(1, 0, 1));
        Art art = new Art(a);
        int artH = Math.min(UI.dp(a, 330), (int) (a.getResources().getDisplayMetrics().heightPixels * 0.42f));
        l.addView(art, UI.lp(UI.MP, artH));
        TextView title = UI.title(a, "", 28); title.setGravity(Gravity.CENTER);
        l.addView(title, UI.lpm(a, UI.MP, UI.WC, 0, 18, 0, 8));
        TextView body = UI.text(a, "", 15.5f, Th.sub, null); body.setGravity(Gravity.CENTER); body.setMinLines(3);
        l.addView(body, UI.lpm(a, UI.MP, UI.WC, 8, 0, 8, 22));
        l.addView(new View(a), UI.lp(1, 0, 1));
        Dots dots = new Dots(a); l.addView(dots, UI.lp(UI.dp(a, 120), UI.dp(a, 12)));
        LinearLayout next = UI.btn(a, "next", "", 0); next.setMinimumHeight(UI.dp(a, 56));
        l.addView(next, UI.lpm(a, UI.MP, UI.WC, 0, 22, 0, 0));
        root.addView(l, new FrameLayout.LayoutParams(-1, -1));

        Runnable finish = () -> { new Prefs(a).put("introDone", true); root.removeAllViews(); done.run(); };
        Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            int i = page[0]; String[] s = (L.en ? EN : BN)[i];
            title.setText(s[0]); body.setText(s[1]);
            art.set(i); dots.set(i);
            boolean last = i == ICON.length - 1;
            ((TextView) next.getChildAt(1)).setText(last ? (L.en ? "Get started" : "শুরু করুন") : (L.en ? "Next" : "পরবর্তী"));
            skip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
            for (View v : new View[]{title, body}) { v.setAlpha(0); v.setTranslationY(UI.dp(a, 14)); v.animate().alpha(1).translationY(0).setDuration(350).start(); }
        };
        Runnable fwd = () -> { if (page[0] < ICON.length - 1) { page[0]++; paint[0].run(); } else finish.run(); };
        Runnable bwd = () -> { if (page[0] > 0) { page[0]--; paint[0].run(); } };
        next.setOnClickListener(v -> fwd.run());
        skip.setOnClickListener(v -> finish.run());
        GestureDetector gd = new GestureDetector(a, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (Math.abs(vx) < Math.abs(vy)) return false;
                if (vx < 0) fwd.run(); else bwd.run(); return true;
            }
        });
        art.setOnTouchListener((v, e) -> gd.onTouchEvent(e));
        paint[0].run();
    }

    /** Big rounded card with the slide's icon and floating bubbles. */
    static class Art extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); int i; float t, enter = 1;
        Art(Context c) { super(c); }
        void set(int k) { i = k; enter = 0; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(); t += 0.016f; if (enter < 1) enter = Math.min(1, enter + 0.06f);
            float s = Math.min(w * 0.78f, h * 0.86f), cx = w / 2, cy = h / 2;
            float e = 1 - (1 - enter) * (1 - enter) * (1 - enter); // ease out
            float sc = 0.86f + 0.14f * e;
            c.save(); c.scale(sc, sc, cx, cy);
            RectF r = new RectF(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2);
            p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, GRAD[i][0], GRAD[i][1], Shader.TileMode.CLAMP));
            p.setAlpha((int) (255 * e)); c.drawRoundRect(r, s * 0.16f, s * 0.16f, p); p.setShader(null);
            // floating bubbles
            for (int k = 0; k < 6; k++) {
                float a = t * (0.6f + k * 0.13f) + k * 1.7f;
                float bx = cx + (float) Math.cos(a) * s * (0.28f + 0.03f * k), by = cy + (float) Math.sin(a * 0.9f) * s * (0.26f + 0.025f * k);
                p.setColor(Th.alpha(0xFFFFFFFF, 0.08f + 0.03f * (k % 3))); c.drawCircle(bx, by, s * (0.04f + 0.015f * k), p);
            }
            // glow + icon
            p.setShader(new RadialGradient(cx, cy, s * 0.36f, 0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)); c.drawCircle(cx, cy, s * 0.36f, p); p.setShader(null);
            p.setColor(0x26FFFFFF); c.drawCircle(cx, cy, s * 0.24f, p);
            float bob = (float) Math.sin(t * 2) * s * 0.012f;
            Icons.draw(c, ICON[i], cx, cy + bob, s * 0.3f, 0xFFFFFFFF);
            c.restore();
            postInvalidateOnAnimation();
        }
    }

    static class Dots extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); int i; float x;
        Dots(Context c) { super(c); }
        void set(int k) { i = k; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float h = getHeight(), gap = h * 1.6f, n = ICON.length, total = (n - 1) * gap + h * 3, sx = (getWidth() - total) / 2;
            x += (i - x) * 0.25f; if (Math.abs(i - x) > 0.01f) postInvalidateOnAnimation(); else x = i;
            for (int k = 0; k < n; k++) { p.setColor(Th.alpha(Th.ink, 0.18f)); float cx = sx + k * gap + (k > x ? h * 2 : 0) + h / 2; c.drawCircle(cx, h / 2, h * 0.32f, p); }
            p.setColor(Th.a1); float ax = sx + x * gap; c.drawRoundRect(new RectF(ax, 0, ax + h * 3, h), h / 2, h / 2, p);
        }
    }
}
