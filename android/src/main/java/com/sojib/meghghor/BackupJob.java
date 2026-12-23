package com.sojib.meghghor;

import android.app.job.JobParameters;
import android.app.job.JobService;

/** Periodic auto backup: scan folders, then upload for up to nine minutes (the rest continues next run). */
public class BackupJob extends JobService {
    @Override public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            try {
                if (new Prefs(this).autoBackup() && Backup.conditionsOk(this)) {
                    Backup.scan(this);
                    Worker.runBlocking(this, System.currentTimeMillis() + 9 * 60 * 1000);
                }
            } finally { jobFinished(params, false); }
        }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params) { Worker.requestStop(); return true; }
}
