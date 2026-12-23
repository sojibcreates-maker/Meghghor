package com.sojib.meghghor;

import android.app.Application;
import android.content.Context;
import java.io.*;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((th, e) -> { save(this, e); if (def != null) def.uncaughtException(th, e); });
        try {
            L.load(this);
            Th.load(this);
            if (new Prefs(this).hasKeys()) Tg.get(this);
        } catch (Throwable t) { save(this, t); }
    }

    /** Keeps the last crash so the next launch can show it. */
    static void save(Context c, Throwable e) {
        try {
            StringWriter sw = new StringWriter(); e.printStackTrace(new PrintWriter(sw));
            String head = "Meghghor " + c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName + " · Android " + android.os.Build.VERSION.RELEASE + " · " + android.os.Build.MODEL + "\n";
            try (Writer w = new OutputStreamWriter(new FileOutputStream(new File(c.getFilesDir(), "crash.txt")), "UTF-8")) { w.write(head + sw); }
        } catch (Throwable ignored) {}
    }
}
