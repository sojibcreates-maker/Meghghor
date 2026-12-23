package com.sojib.meghghor;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

/** Settings, stored on the phone only. */
public class Prefs {
    final SharedPreferences sp;
    public Prefs(Context c) { sp = c.getApplicationContext().getSharedPreferences("megh", Context.MODE_PRIVATE); }

    int i(String k, int d) { try { return sp.getInt(k, d); } catch (Exception e) { return d; } }
    long l(String k, long d) { try { return sp.getLong(k, d); } catch (Exception e) { return d; } }
    boolean b(String k, boolean d) { try { return sp.getBoolean(k, d); } catch (Exception e) { return d; } }
    String s(String k, String d) { try { String v = sp.getString(k, d); return v == null ? d : v; } catch (Exception e) { return d; } }
    public void put(String k, Object v) {
        SharedPreferences.Editor e = sp.edit();
        if (v instanceof Integer) e.putInt(k, (Integer) v);
        else if (v instanceof Long) e.putLong(k, (Long) v);
        else if (v instanceof Boolean) e.putBoolean(k, (Boolean) v);
        else e.putString(k, String.valueOf(v));
        e.apply();
    }

    public int apiId() { return Config.API_ID != 0 ? Config.API_ID : i("apiId", 0); }
    public String apiHash() { return Config.API_ID != 0 ? Config.API_HASH : s("apiHash", ""); }
    public boolean hasKeys() { return apiId() != 0 && apiHash().length() > 10; }

    public long storageChat() { return l("chat", 0); }
    public int theme() { return i("theme", 1); }          // 0 system, 1 light (default), 2 dark, 3 glass
    public boolean autoSort() { return b("autoSort", true); }
    public boolean grid() { return b("grid", true); }
    public boolean showHidden() { return b("hidden", false); }

    // backup
    public boolean autoBackup() { return b("auto", false); }
    public boolean wifiOnly() { return b("wifi", true); }
    public boolean chargingOnly() { return b("charging", false); }
    public int backupHours() { return i("every", 1); }     // 1, 6, 24
    public long lastScan() { return l("lastScan", 0); }
    public Set<String> backupDirs() { return new HashSet<>(sp.getStringSet("dirs", new HashSet<String>())); }
    public void backupDirs(Set<String> s) { sp.edit().putStringSet("dirs", new HashSet<>(s)).apply(); }

    // privacy
    public boolean encrypt() { return b("enc", false); }
    public String encPass() { return s("encPass", ""); }
    public String pin() { return s("pin", ""); }
    public boolean hideNames() { return b("hideNames", false); }
}
