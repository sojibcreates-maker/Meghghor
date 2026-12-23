package com.sojib.meghghor;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/** Foreground service: keeps uploads and downloads going with the screen off, and shows progress. */
public class SyncService extends Service {
    static final String CH = "sync"; static final int ID = 41;
    Worker.L l; NotificationManager nm; long lastN; boolean started;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel(CH, L.t("ব্যাকআপ ও সিঙ্ক"), NotificationManager.IMPORTANCE_LOW));
        Notification n = note(L.t("মেঘঘর চালু আছে"), L.t("ফাইল প্রস্তুত হচ্ছে…"), 0);
        if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(ID, n);
        if (started) return START_NOT_STICKY;
        started = true;
        l = (q, p, label) -> {
            long now = System.currentTimeMillis();
            if (q != null && now - lastN > 800) { lastN = now; int left = Db.get(this).pending();
                nm.notify(ID, note((q.kind == 0 ? L.t("আপলোড: ") : L.t("ডাউনলোড: ")) + q.name, label + L.t(" · বাকি ") + UI.bn(left), (int) (p * 100))); }
        };
        Worker.listen(l);
        new Thread(() -> {
            PowerManager.WakeLock wl = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "megh:sync");
            wl.acquire(6 * 3600 * 1000L);
            try { if (new Prefs(this).autoBackup()) Backup.scan(this); Worker.runBlocking(this, Long.MAX_VALUE); }
            finally { if (wl.isHeld()) wl.release(); Worker.unlisten(l); done(); }
        }).start();
        return START_NOT_STICKY;
    }

    void done() {
        started = false;
        stopForeground(true);
        int failed = Db.get(this).queue("status=3").size();
        if (failed > 0) nm.notify(ID + 1, note(L.t("কিছু ফাইল আপলোড হয়নি"), UI.bn(failed) + L.t("টি ব্যর্থ · অ্যাপে আবার চেষ্টা করুন"), -1));
        stopSelf();
    }

    Notification note(String t, String s, int prog) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.stat_sys_upload).setContentTitle(t).setContentText(s).setOnlyAlertOnce(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        if (prog >= 0) b.setProgress(100, prog, prog == 0).setOngoing(true);
        return b.build();
    }
}
