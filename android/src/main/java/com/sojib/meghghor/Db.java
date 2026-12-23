package com.sojib.meghghor;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.*;

/** Local index of the cloud, the upload/download queue and what has been backed up. */
public class Db extends SQLiteOpenHelper {
    static Db inst;
    public static synchronized Db get(Context c) { if (inst == null) inst = new Db(c.getApplicationContext()); return inst; }
    Db(Context c) { super(c, "megh.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE files(id INTEGER PRIMARY KEY AUTOINCREMENT, grp TEXT UNIQUE, name TEXT, folder TEXT, size INTEGER, mime TEXT," +
                " date INTEGER, star INTEGER DEFAULT 0, enc INTEGER DEFAULT 0, parts INTEGER DEFAULT 1, msgs TEXT, thumb INTEGER DEFAULT 0, local TEXT, hash TEXT, mtime INTEGER DEFAULT 0)");
        d.execSQL("CREATE INDEX f_folder ON files(folder)");
        d.execSQL("CREATE TABLE folders(path TEXT PRIMARY KEY, color INTEGER DEFAULT 0)");
        d.execSQL("CREATE TABLE queue(id INTEGER PRIMARY KEY AUTOINCREMENT, kind INTEGER, path TEXT, folder TEXT, name TEXT, size INTEGER," +
                " status INTEGER DEFAULT 0, progress REAL DEFAULT 0, err TEXT, auto INTEGER DEFAULT 0, ref INTEGER DEFAULT 0, added INTEGER)");
        d.execSQL("CREATE TABLE backed(path TEXT PRIMARY KEY, size INTEGER, mtime INTEGER, grp TEXT)");
    }
    @Override public void onUpgrade(SQLiteDatabase d, int o, int n) {}

    // ------------------------------------------------------------------ cloud files
    public static class F {
        public long id, size, date, thumb, mtime; public String grp, name, folder, mime, msgs, local, hash; public boolean star, enc; public int parts;
        public long[] msgIds() {
            if (msgs == null || msgs.isEmpty()) return new long[0];
            String[] s = msgs.split(","); long[] r = new long[s.length];
            for (int i = 0; i < s.length; i++) r[i] = Long.parseLong(s[i].trim()); return r;
        }
        public String icon() { return Icons.forFile(name, mime); }
        public boolean media() { String i = icon(); return i.equals("image") || i.equals("video"); }
    }
    static F readF(Cursor c) {
        F f = new F();
        f.id = c.getLong(0); f.grp = c.getString(1); f.name = c.getString(2); f.folder = c.getString(3); f.size = c.getLong(4); f.mime = c.getString(5);
        f.date = c.getLong(6); f.star = c.getInt(7) == 1; f.enc = c.getInt(8) == 1; f.parts = c.getInt(9); f.msgs = c.getString(10); f.thumb = c.getLong(11);
        f.local = c.getString(12); f.hash = c.getString(13); f.mtime = c.getLong(14);
        return f;
    }
    static final String FCOLS = "id,grp,name,folder,size,mime,date,star,enc,parts,msgs,thumb,local,hash,mtime";

    public List<F> files(String where, String[] args, String order) {
        List<F> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + FCOLS + " FROM files" + (where == null ? "" : " WHERE " + where) + " ORDER BY " + (order == null ? "date DESC" : order), args)) {
            while (c.moveToNext()) out.add(readF(c));
        }
        return out;
    }
    public F file(long id) { List<F> l = files("id=?", new String[]{"" + id}, null); return l.isEmpty() ? null : l.get(0); }
    public F byGrp(String g) { List<F> l = files("grp=?", new String[]{g}, null); return l.isEmpty() ? null : l.get(0); }

    public void putFile(F f) {
        ContentValues v = new ContentValues();
        v.put("grp", f.grp); v.put("name", f.name); v.put("folder", f.folder); v.put("size", f.size); v.put("mime", f.mime); v.put("date", f.date);
        v.put("star", f.star ? 1 : 0); v.put("enc", f.enc ? 1 : 0); v.put("parts", f.parts); v.put("msgs", f.msgs); v.put("thumb", f.thumb);
        v.put("local", f.local); v.put("hash", f.hash); v.put("mtime", f.mtime);
        getWritableDatabase().insertWithOnConflict("files", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }
    public void deleteFile(long id) { getWritableDatabase().delete("files", "id=?", new String[]{"" + id}); }
    public void clearFiles() { getWritableDatabase().delete("files", null, null); }

    public long[] cloudStats() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*), IFNULL(SUM(size),0) FROM files WHERE folder NOT LIKE '/.trash%'", null)) {
            c.moveToFirst(); return new long[]{c.getLong(0), c.getLong(1)};
        }
    }

    /** Direct child folders of a cloud path, from file paths and saved folders. */
    public List<String> subFolders(String parent) {
        TreeSet<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        String pre = parent.endsWith("/") ? parent : parent + "/";
        List<String> all = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT DISTINCT folder FROM files", null)) { while (c.moveToNext()) all.add(c.getString(0)); }
        try (Cursor c = getReadableDatabase().rawQuery("SELECT path FROM folders", null)) { while (c.moveToNext()) all.add(c.getString(0)); }
        for (String f : all) {
            if (f == null || !f.startsWith(pre) || f.length() <= pre.length() || f.startsWith("/.trash")) continue;
            String rest = f.substring(pre.length());
            int i = rest.indexOf('/');
            set.add(pre + (i < 0 ? rest : rest.substring(0, i)));
        }
        return new ArrayList<>(set);
    }
    public int folderColor(String path) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT color FROM folders WHERE path=?", new String[]{path})) { return c.moveToFirst() ? c.getInt(0) : 0; }
    }
    public int failedCount() { try (android.database.Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM queue WHERE status=3", null)) { return c.moveToFirst() ? c.getInt(0) : 0; } }

    public void putFolder(String path, int color) {
        ContentValues v = new ContentValues(); v.put("path", path); v.put("color", color);
        getWritableDatabase().insertWithOnConflict("folders", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }
    public void deleteFolder(String path) { getWritableDatabase().delete("folders", "path=? OR path LIKE ?", new String[]{path, path + "/%"}); }
    public int[] folderStats(String path) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM files WHERE folder=? OR folder LIKE ?", new String[]{path, path + "/%"})) {
            c.moveToFirst(); return new int[]{c.getInt(0)};
        }
    }

    // ------------------------------------------------------------------ queue
    public static class Q { public long id, size, ref, added; public int kind, status; public float progress; public String path, folder, name, err; public boolean auto; }
    public static final int WAIT = 0, RUN = 1, DONE = 2, FAIL = 3, PAUSE = 4;

    public long enqueue(int kind, String path, String folder, String name, long size, boolean auto, long ref) {
        ContentValues v = new ContentValues();
        v.put("kind", kind); v.put("path", path); v.put("folder", folder); v.put("name", name); v.put("size", size);
        v.put("auto", auto ? 1 : 0); v.put("ref", ref); v.put("added", System.currentTimeMillis()); v.put("status", WAIT);
        return getWritableDatabase().insert("queue", null, v);
    }
    public boolean queued(String path) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM queue WHERE kind=0 AND path=? AND status IN (0,1,4)", new String[]{path})) { return c.moveToFirst(); }
    }
    public List<Q> queue(String where) {
        List<Q> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id,kind,path,folder,name,size,status,progress,err,auto,ref,added FROM queue" + (where == null ? "" : " WHERE " + where) + " ORDER BY id", null)) {
            while (c.moveToNext()) {
                Q q = new Q(); q.id = c.getLong(0); q.kind = c.getInt(1); q.path = c.getString(2); q.folder = c.getString(3); q.name = c.getString(4);
                q.size = c.getLong(5); q.status = c.getInt(6); q.progress = c.getFloat(7); q.err = c.getString(8); q.auto = c.getInt(9) == 1; q.ref = c.getLong(10); q.added = c.getLong(11);
                out.add(q);
            }
        }
        return out;
    }
    public Q nextJob() { List<Q> l = queue("id=(SELECT MIN(id) FROM queue WHERE status=0)"); return l.isEmpty() ? null : l.get(0); }
    public void setStatus(long id, int st, String err) {
        ContentValues v = new ContentValues(); v.put("status", st); v.put("err", err); if (st == DONE) v.put("progress", 1f);
        getWritableDatabase().update("queue", v, "id=?", new String[]{"" + id});
    }
    public void setProgress(long id, float p) { ContentValues v = new ContentValues(); v.put("progress", p); getWritableDatabase().update("queue", v, "id=?", new String[]{"" + id}); }
    public int pending() { try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM queue WHERE status IN (0,1)", null)) { c.moveToFirst(); return c.getInt(0); } }
    public void clearDone() { getWritableDatabase().delete("queue", "status=2", null); }
    public void retryFailed() { getWritableDatabase().execSQL("UPDATE queue SET status=0, err=NULL WHERE status=3 OR status=4"); }
    public void pauseAll() { getWritableDatabase().execSQL("UPDATE queue SET status=4 WHERE status=0"); }
    public void resetRunning() { getWritableDatabase().execSQL("UPDATE queue SET status=0 WHERE status=1"); }
    public void removeJob(long id) { getWritableDatabase().delete("queue", "id=?", new String[]{"" + id}); }

    // ------------------------------------------------------------------ backed up
    public void markBacked(String path, long size, long mtime, String grp) {
        ContentValues v = new ContentValues(); v.put("path", path); v.put("size", size); v.put("mtime", mtime); v.put("grp", grp);
        getWritableDatabase().insertWithOnConflict("backed", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }
    public boolean isBacked(String path, long size) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM backed WHERE path=? AND size=?", new String[]{path, "" + size})) { return c.moveToFirst(); }
    }
    public HashSet<String> backedPaths() {
        HashSet<String> s = new HashSet<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT path FROM backed", null)) { while (c.moveToNext()) s.add(c.getString(0)); }
        return s;
    }
    public int backedCount() { try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM backed", null)) { c.moveToFirst(); return c.getInt(0); } }
    /** Rebuild "backed" from cloud files that remember their source path (after a re-sync). */
    public void backedFromFiles() {
        getWritableDatabase().execSQL("INSERT OR IGNORE INTO backed(path,size,mtime,grp) SELECT local,size,mtime,grp FROM files WHERE local IS NOT NULL AND local<>'' AND enc>=0");
    }
}
