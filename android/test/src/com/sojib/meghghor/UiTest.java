package com.sojib.meghghor;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;
import java.io.FileOutputStream;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi", application = android.app.Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@org.robolectric.annotation.ConscryptMode(org.robolectric.annotation.ConscryptMode.Mode.OFF)
public class UiTest {
    static void shot(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(1233, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2673, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, 1233, 2673);
        Bitmap b = Bitmap.createBitmap(1233, 2673, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        try (FileOutputStream o = new FileOutputStream("/workspace/work/android/robo/shots/" + name + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 90, o); }
    }

    @Test public void intro() throws Exception {
        String lang = System.getProperty("lang", "bn");
        android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication();
        c.getSharedPreferences("megh", 0).edit().putString("lang", lang).putInt("theme", Integer.getInteger("theme", 1)).commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        shot(a.root, lang + "-intro1");
        a.root.findViewById(0);
        // press "next" through all slides
        for (int i = 0; i < 4; i++) { View next = find(a.root); next.performClick(); ShadowLooper.idleMainLooper(); }
        shot(a.root, lang + "-intro5");
        find(a.root).performClick(); ShadowLooper.idleMainLooper();
        shot(a.root, lang + "-keys");
    }

    @Test @Config(application = App.class) public void main() throws Exception {
        String lang = System.getProperty("lang", "bn");
        android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication();
        c.getSharedPreferences("megh", 0).edit().putString("lang", lang).putBoolean("introDone", true).putInt("apiId", 123456).putString("apiHash", "0123456789abcdef0123456789abcdef").putInt("theme", Integer.getInteger("theme", 1)).commit();
        Db.get(c).enqueue(0, "/sdcard/x.jpg", "/", "x.jpg", 10, false, 0);
        System.out.println("nextJob=" + (Db.get(c).nextJob() != null) + " pending=" + Db.get(c).pending() + " failed=" + Db.get(c).failedCount());
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        for (int i = 0; i < 20 && !a.mainShown; i++) { Thread.sleep(100); ShadowLooper.idleMainLooper(); }
        System.out.println("mainShown=" + a.mainShown);
        for (int t = 0; t < 5; t++) { a.select(t); ShadowLooper.idleMainLooper(); Thread.sleep(300); ShadowLooper.idleMainLooper(); System.out.println("tab " + t + " ok"); shot(a.root, lang + "-tab" + t); }
        a.select(0);
        Settings.open(a); ShadowLooper.idleMainLooper(); System.out.println("settings ok"); shot(a.root, lang + "-settings"); a.closeOverlay();
        Ai.open(a); ShadowLooper.idleMainLooper(); System.out.println("ai ok"); shot(a.root, lang + "-ai"); a.closeOverlay();
        Notes.open(a); ShadowLooper.idleMainLooper(); System.out.println("notes ok"); shot(a.root, lang + "-notes"); a.closeOverlay();
        Tools.analyze(a); ShadowLooper.idleMainLooper(); System.out.println("analyze ok"); shot(a.root, lang + "-analyze"); a.closeOverlay();
        Tools.queue(a); ShadowLooper.idleMainLooper(); System.out.println("queue ok"); shot(a.root, lang + "-queue"); a.closeOverlay();
        Tools.recycleBin(a); ShadowLooper.idleMainLooper(); System.out.println("bin ok"); shot(a.root, lang + "-bin"); a.closeOverlay();
        Settings.vault(a); ShadowLooper.idleMainLooper(); System.out.println("vault ok"); shot(a.root, lang + "-vault"); a.closeOverlay();
        Settings.backup(a); ShadowLooper.idleMainLooper(); System.out.println("backup ok"); shot(a.root, lang + "-backup"); a.closeOverlay();
        Thread.sleep(3000); ShadowLooper.idleMainLooper();
        System.out.println("crashfile=" + new java.io.File(c.getFilesDir(), "crash.txt").exists());
    }

    /** last clickable LinearLayout = the big button */
    static View find(View v) {
        View best = null;
        if (v instanceof android.widget.LinearLayout && v.isClickable() && ((android.widget.LinearLayout) v).getChildCount() == 2 && ((android.widget.LinearLayout) v).getChildAt(0) instanceof UI.IconView) best = v;
        if (v instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) { View r = find(((android.view.ViewGroup) v).getChildAt(i)); if (r != null) best = r; }
        return best;
    }
}
