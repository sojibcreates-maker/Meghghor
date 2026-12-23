package com.sojib.meghghor;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/** Runs the upload/download queue one job at a time, and scans backup folders for new files. */
public class Worker {
    public interface L { void changed(Db.Q current, float progress, String label); }
    static final CopyOnWriteArrayList<L> ls = new CopyOnWriteArrayList<>();
    static final Handler main = new Handler(Looper.getMainLooper());
    static volatile boolean running, stop;
    public static volatile Db.Q current; public static volatile float curP; public static volatile String curLabel = "";

    public static void listen(L l) { ls.add(l); }
    public static void unlisten(L l) { ls.remove(l); }
    static void emit() { Db.Q q = current; float p = curP; String s = curLabel; main.post(() -> { for (L l : ls) l.changed(q, p, s); }); }
    public static boolean busy() { return running; }
    public static void requestStop() { stop = true; }

    /** Processes jobs until the queue is empty, the deadline passes, or stop is requested. Blocking. */
    public static void runBlocking(Context ctx, long deadline) {
        synchronized (Worker.class) { if (running) return; running = true; stop = false; }
        Db db = Db.get(ctx);
        db.resetRunning();
        try {
            Tg tg = Tg.get(ctx);
            for (int i = 0; i < 60 && !tg.ready(); i++) try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            if (!tg.ready()) return;
            Db.Q q;
            while (!stop && System.currentTimeMillis() < deadline && (q = db.nextJob()) != null) {
                if (q.auto && !Backup.conditionsOk(ctx)) break;
                current = q; curP = 0; curLabel = com.sojib.meghghor.L.t("শুরু হচ্ছে…"); emit();
                db.setStatus(q.id, Db.RUN, null);
                final long qid = q.id; final long[] lastSave = {0};
                String err;
                if (q.kind == 0) err = Cloud.upload(ctx, q, (f, label) -> {
                    curP = f; curLabel = label; long now = System.currentTimeMillis();
                    if (now - lastSave[0] > 700) { lastSave[0] = now; db.setProgress(qid, f); emit(); }
                });
                else {
                    Db.F f = db.file(q.ref);
                    if (f == null) err = com.sojib.meghghor.L.t("ফাইলটি আর ক্লাউডে নেই");
                    else {
                        File tmp = new File(Cloud.tmpDir(ctx, "dl"), f.grp + "_" + f.name);
                        err = Cloud.fetch(ctx, f, tmp, (p, label) -> { curP = p; curLabel = label; long now = System.currentTimeMillis();
                            if (now - lastSave[0] > 700) { lastSave[0] = now; db.setProgress(qid, p); emit(); } });
                        if (err == null) { try { curLabel = com.sojib.meghghor.L.t("সেভ: ") + Cloud.saveToDownloads(ctx, tmp, f.name, f.mime); } catch (Exception e) { err = e.getMessage(); } tmp.delete(); }
                    }
                }
                db.setStatus(q.id, err == null ? Db.DONE : Db.FAIL, err);
                curP = 1; emit();
            }
        } catch (Throwable t) {
            android.util.Log.e("Meghghor", "worker", t); // never let a background job close the app
        } finally {
            current = null; running = false; emit();
            new Prefs(ctx).put("lastRun", System.currentTimeMillis());
        }
    }

    /** Start the foreground service so work continues with the screen off. */
    public static void kick(Context ctx) {
        if (running) return;
        try {
            android.content.Intent i = new android.content.Intent(ctx, SyncService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i); else ctx.startService(i);
        } catch (Throwable t) { // background start not allowed: run in-process
            new Thread(() -> runBlocking(ctx, System.currentTimeMillis() + 9 * 60 * 1000)).start();
        }
    }

    // ------------------------------------------------------------------ scheduling
    public static void schedule(Context ctx) {
        Prefs p = new Prefs(ctx);
        JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return;
        if (!p.autoBackup()) { js.cancel(7); return; }
        JobInfo.Builder b = new JobInfo.Builder(7, new ComponentName(ctx, BackupJob.class))
                .setPeriodic(Math.max(15, p.backupHours() * 60) * 60 * 1000L)
                .setRequiredNetworkType(p.wifiOnly() ? JobInfo.NETWORK_TYPE_UNMETERED : JobInfo.NETWORK_TYPE_ANY)
                .setRequiresCharging(p.chargingOnly())
                .setPersisted(true);
        try { js.schedule(b.build()); } catch (Throwable ignored) {}
    }

    public static File root() { return Environment.getExternalStorageDirectory(); }
}
