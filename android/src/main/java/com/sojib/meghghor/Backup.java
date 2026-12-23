package com.sojib.meghghor;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import java.io.File;
import java.util.*;

/** Auto backup: which phone folders to watch, and finding files not yet in the cloud. */
public class Backup {
    /** {label, relative path} of folders most people want backed up. */
    public static final String[][] SUGGEST = {
            {L.t("ক্যামেরা"), "DCIM/Camera"}, {L.t("স্ক্রিনশট"), "Pictures/Screenshots"}, {L.t("স্ক্রিনশট (DCIM)"), "DCIM/Screenshots"},
            {L.t("WhatsApp ছবি"), "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images"},
            {L.t("WhatsApp ভিডিও"), "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video"},
            {L.t("WhatsApp ডকুমেন্ট"), "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents"},
            {L.t("WhatsApp ভয়েস"), "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes"},
            {L.t("ডাউনলোড"), "Download"}, {L.t("ডকুমেন্ট"), "Documents"}, {L.t("ছবি (Pictures)"), "Pictures"}, {L.t("মুভি"), "Movies"},
            {"Telegram", "Telegram"}, {L.t("রেকর্ডিং"), "Recordings"}, {L.t("মিউজিক"), "Music"}
    };

    public static List<String[]> available() {
        List<String[]> out = new ArrayList<>();
        File root = Worker.root();
        for (String[] s : SUGGEST) if (new File(root, s[1]).isDirectory()) out.add(new String[]{s[0], new File(root, s[1]).getAbsolutePath()});
        return out;
    }

    public static boolean conditionsOk(Context c) {
        Prefs p = new Prefs(c);
        if (p.wifiOnly()) {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities nc = cm == null ? null : cm.getNetworkCapabilities(cm.getActiveNetwork());
            if (nc == null || !nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) return false;
        }
        if (p.chargingOnly()) {
            Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int st = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            if (st != BatteryManager.BATTERY_STATUS_CHARGING && st != BatteryManager.BATTERY_STATUS_FULL) return false;
        }
        return true;
    }

    /** Adds every new or changed file in the chosen folders to the queue. Returns how many were added. */
    public static int scan(Context c) {
        Db db = Db.get(c); Prefs p = new Prefs(c);
        HashSet<String> backed = db.backedPaths();
        int added = 0;
        for (String dir : p.backupDirs()) {
            File d = new File(dir);
            if (!d.isDirectory()) continue;
            String cloudFolder = "/ব্যাকআপ/" + d.getName();
            ArrayDeque<File> st = new ArrayDeque<>(); st.push(d);
            int depth = 0;
            while (!st.isEmpty() && depth++ < 5000) {
                File cur = st.pop(); File[] ls = cur.listFiles();
                if (ls == null) continue;
                for (File f : ls) {
                    if (f.getName().startsWith(".")) continue;
                    if (f.isDirectory()) { st.push(f); continue; }
                    if (f.length() == 0) continue;
                    String path = f.getAbsolutePath();
                    if (backed.contains(path) && db.isBacked(path, f.length())) continue;
                    if (db.queued(path)) continue;
                    String rel = cur.getAbsolutePath().substring(d.getAbsolutePath().length());
                    db.enqueue(0, path, cloudFolder + rel, f.getName(), f.length(), true, 0);
                    added++;
                }
            }
        }
        p.put("lastScan", System.currentTimeMillis());
        return added;
    }
}
