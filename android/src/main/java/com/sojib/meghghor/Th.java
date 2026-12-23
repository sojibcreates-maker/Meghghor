package com.sojib.meghghor;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;

/** "Night Sky" palette: deep navy, sky cyan to violet, glass cards. */
public class Th {
    public static boolean dark, glass;
    public static int bg, bg2, surface, surface2, ink, sub, line, a1, a2, onAccent, err, ok, warn;
    public static Typeface body, bold;
    public static final int[] FOLDER = {0xFF4B5563, 0xFF3B82F6, 0xFF8B5CF6, 0xFFEC4899, 0xFFF59E0B, 0xFF22C55E, 0xFF14B8A6, 0xFFEF4444};
    public static int heroC;
    /** the dark "hero" card colour */
    public static int hero() { return heroC; }

    /** Theme list shown in settings: name (Bangla key), preview colour. */
    public static final String[] NAMES = {"সিস্টেম", "লাইট", "ডার্ক", "গ্লাস", "AMOLED কালো", "সমুদ্র নীল", "গোলাপি", "সবুজ বন", "ল্যাভেন্ডার", "সূর্যাস্ত"};
    public static final int[] PREVIEW = {0xFF8A8F98, 0xFF15171C, 0xFF22252C, 0xFF3B3470, 0xFF000000, 0xFF1D4ED8, 0xFFDB2777, 0xFF15803D, 0xFF7C3AED, 0xFFEA580C};

    public static void load(Context c) {
        int t = new Prefs(c).theme(); if (t < 0 || t >= NAMES.length) t = 1;
        boolean sys = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        glass = t == 3;
        dark = t == 2 || t == 3 || t == 4 || (t == 0 && sys);
        err = 0xFFE5484D; ok = 0xFF22C55E; warn = 0xFFF5A524;
        if (glass) {
            bg = 0xFF141A2E; bg2 = 0xFF2B2152; surface = 0x22FFFFFF; surface2 = 0x16FFFFFF; ink = 0xFFF4F6FF; sub = 0xFFAEB6D6;
            line = 0x30FFFFFF; a1 = 0xFF8FA8FF; a2 = 0xFFB18CFF; onAccent = 0xFF0E1330; heroC = 0x40FFFFFF;
        } else if (t == 4) {
            bg = 0xFF000000; bg2 = 0xFF000000; surface = 0xFF101114; surface2 = 0xFF1A1C20; ink = 0xFFF2F3F5; sub = 0xFF8E949E;
            line = 0xFF1F2227; a1 = 0xFFF2F3F5; a2 = 0xFFD8DBE0; onAccent = 0xFF000000; heroC = 0xFF17191D;
        } else if (dark) {
            bg = 0xFF0E0F12; bg2 = 0xFF1A1D23; surface = 0xFF17191E; surface2 = 0xFF22252C; ink = 0xFFF2F3F5; sub = 0xFF9AA0AB;
            line = 0xFF262A31; a1 = 0xFFF2F3F5; a2 = 0xFFD8DBE0; onAccent = 0xFF111318; heroC = 0xFF22252C;
        } else {
            // modern minimal light: soft grey canvas, white cards, ink accent (or the chosen colour)
            bg = 0xFFF5F6F8; bg2 = 0xFFDCE0E7; surface = 0xFFFFFFFF; surface2 = 0xFFF0F1F4; ink = 0xFF111318; sub = 0xFF6B7280;
            line = 0xFFECEEF2; onAccent = 0xFFFFFFFF; a1 = 0xFF111318; a2 = 0xFF2A2E37; heroC = 0xFF15171C;
            if (t >= 5) {
                int[][] acc = {{0xFF1D4ED8, 0xFF0F2A6B, 0xFFEFF4FF, 0xFFD3E0FF}, {0xFFDB2777, 0xFF6B1238, 0xFFFFF1F6, 0xFFFAD3E3},
                               {0xFF15803D, 0xFF0D3B1F, 0xFFF0F8F2, 0xFFD2EBDA}, {0xFF7C3AED, 0xFF35186B, 0xFFF5F1FF, 0xFFE2D6FF}, {0xFFEA580C, 0xFF6B2606, 0xFFFFF5EE, 0xFFFDDCC6}};
                int[] x = acc[t - 5]; a1 = x[0]; a2 = x[0]; heroC = x[1]; bg = x[2]; bg2 = x[3]; surface2 = blendC(x[2], 0xFFE9ECF1, 0.5f);
            }
        }
        body = tf(c, "HindSiliguri-Regular.ttf");
        bold = tf(c, "HindSiliguri-Bold.ttf");
    }

    static final java.util.HashMap<String, Typeface> cache = new java.util.HashMap<>();
    static Typeface tf(Context c, String f) {
        Typeface t = cache.get(f);
        if (t == null) {
            try { t = Typeface.createFromAsset(c.getAssets(), "fonts/" + f); } catch (Exception e) { t = Typeface.DEFAULT; }
            cache.put(f, t);
        }
        return t;
    }
    static int blendC(int a, int b, float t) { return UI.blend(a, b, t); }
    public static int alpha(int color, float a) { return (color & 0x00FFFFFF) | ((int) (a * 255) << 24); }
}
