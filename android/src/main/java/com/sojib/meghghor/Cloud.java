package com.sojib.meghghor;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.MimeTypeMap;
import org.drinkless.tdlib.TdApi;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

/** Cloud operations: upload a queued file, rebuild the index, fetch a file back, edit, delete. All run on worker threads. */
public class Cloud {
    public interface P { void on(float f, String label); }

    static File tmpDir(Context c, String sub) { File d = new File(c.getCacheDir(), sub); d.mkdirs(); return d; }

    public static String mime(String name) {
        int i = name.lastIndexOf('.');
        String ext = i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.US);
        String m = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if (m == null && ext.equals("heic")) m = "image/heic";
        return m == null ? "application/octet-stream" : m;
    }

    /** Quick fingerprint: SHA-256 of size + first and last 256 KB. Good for duplicate detection without reading whole videos. */
    public static String quickHash(File f) {
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            long len = r.length(); md.update(Long.toString(len).getBytes());
            byte[] b = new byte[256 * 1024]; int n = r.read(b); if (n > 0) md.update(b, 0, n);
            if (len > b.length * 2L) { r.seek(len - b.length); n = r.read(b); if (n > 0) md.update(b, 0, n); }
            byte[] d = md.digest(); StringBuilder s = new StringBuilder();
            for (int i = 0; i < 12; i++) s.append(String.format("%02x", d[i]));
            return s.toString();
        } catch (Exception e) { return ""; }
    }

    // ------------------------------------------------------------------ upload
    /** Returns null on success, or an error message. */
    public static String upload(Context ctx, Db.Q q, P prog) {
        Tg tg = Tg.get(ctx); Db db = Db.get(ctx); Prefs pr = new Prefs(ctx);
        if (!tg.ready()) return L.t("Telegram-এ লগইন নেই");
        long chat = tg.storageChat();
        if (chat == 0) return L.t("স্টোরেজ চ্যানেল তৈরি হয়নি");
        File src = new File(q.path);
        List<File> temps = new ArrayList<>();
        try {
            if (!src.exists() || !src.canRead()) return L.t("ফাইল পাওয়া যায়নি বা পড়ার অনুমতি নেই");
            long size = src.length();
            if (size == 0) return L.t("ফাঁকা ফাইল");
            String name = q.name == null || q.name.isEmpty() ? src.getName() : q.name;
            String hash = quickHash(src);
            // already in the cloud with the same content? just mark it.
            List<Db.F> same = db.files("hash=? AND size=?", new String[]{hash, "" + size}, null);
            if (!hash.isEmpty() && !same.isEmpty() && q.auto) { db.markBacked(src.getAbsolutePath(), size, src.lastModified(), same.get(0).grp); return null; }

            boolean enc = pr.encrypt() && !pr.encPass().isEmpty();
            Meta m = new Meta();
            m.grp = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            m.name = name; m.folder = q.folder == null ? "/" : q.folder;
            if (m.folder.equals("/") && pr.autoSort()) m.folder = typeFolder(name); m.size = size; m.mime = mime(name); m.enc = enc;
            m.mtime = src.lastModified(); m.local = q.auto || q.kind == 0 ? src.getAbsolutePath() : ""; m.hash = hash;

            // thumbnail for media (never for encrypted files, so nothing leaks)
            String thumb = null; int tw = 0, th = 0;
            if (!enc) { File t = makeThumb(ctx, src, m.mime); if (t != null) { temps.add(t); thumb = t.getAbsolutePath(); BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeFile(thumb, o); tw = o.outWidth; th = o.outHeight; } }

            // build the pieces: optional encryption, then split into ≤1.9 GB parts
            List<String> pieces = new ArrayList<>();
            File work = src;
            if (enc) {
                prog.on(0, L.t("এনক্রিপ্ট হচ্ছে…"));
                File e = new File(tmpDir(ctx, "up"), m.grp + ".mge"); temps.add(e);
                Crypt.encrypt(ctx, new FileInputStream(src), e, pr.encPass(), d -> prog.on(d * 0.15f / size, L.t("এনক্রিপ্ট হচ্ছে…")));
                work = e;
            }
            long wl = work.length();
            if (wl > Config.PART_SIZE) {
                int parts = (int) ((wl + Config.PART_SIZE - 1) / Config.PART_SIZE);
                try (InputStream in = new BufferedInputStream(new FileInputStream(work), 1 << 16)) {
                    byte[] buf = new byte[1 << 16];
                    for (int i = 0; i < parts; i++) {
                        File pf = new File(tmpDir(ctx, "up"), m.grp + ".part" + (i + 1)); temps.add(pf);
                        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(pf), 1 << 16)) {
                            long left = Math.min(Config.PART_SIZE, wl - (long) i * Config.PART_SIZE); int n;
                            while (left > 0 && (n = in.read(buf, 0, (int) Math.min(buf.length, left))) > 0) { os.write(buf, 0, n); left -= n; }
                        }
                        prog.on(0.15f * (i + 1) / parts, L.t("ভাগ করা হচ্ছে ") + UI.bn(i + 1) + "/" + UI.bn(parts));
                        pieces.add(pf.getAbsolutePath());
                    }
                }
                m.parts = parts;
            } else pieces.add(work.getAbsolutePath());

            List<Long> msgIds = new ArrayList<>(); long thumbId = 0;
            for (int i = 0; i < pieces.size(); i++) {
                m.part = i + 1;
                final int pi = i; final int pc = pieces.size();
                String label = pc > 1 ? L.t("আপলোড ") + UI.bn(pi + 1) + "/" + UI.bn(pc) : L.t("আপলোড হচ্ছে…");
                TdApi.Object r = tg.upload(chat, pieces.get(i), m.caption(), i == 0 ? thumb : null, tw, th,
                        (done, total) -> { if (total > 0) prog.on(0.15f + 0.85f * (pi + done / (float) total) / pc, label); }, 6 * 60);
                if (r instanceof TdApi.Error) {
                    if (!msgIds.isEmpty()) { long[] ids = new long[msgIds.size()]; for (int k = 0; k < ids.length; k++) ids[k] = msgIds.get(k); tg.send(new TdApi.DeleteMessages(chat, ids, true), null); }
                    return ((TdApi.Error) r).message;
                }
                TdApi.Message msg = (TdApi.Message) r;
                msgIds.add(msg.id);
                if (i == 0 && Tg.thumbFile(msg) != null) thumbId = 1;
            }
            Db.F f = new Db.F();
            f.grp = m.grp; f.name = m.name; f.folder = m.folder; f.size = size; f.mime = m.mime; f.date = System.currentTimeMillis();
            f.enc = enc; f.parts = m.parts; f.thumb = thumbId; f.local = m.local; f.hash = hash; f.mtime = m.mtime;
            StringBuilder sb = new StringBuilder(); for (Long id : msgIds) { if (sb.length() > 0) sb.append(','); sb.append(id); }
            f.msgs = sb.toString();
            db.putFile(f);
            db.markBacked(src.getAbsolutePath(), size, src.lastModified(), m.grp);
            return null;
        } catch (Throwable t) {
            return t.getMessage() == null ? t.toString() : t.getMessage();
        } finally {
            for (File t : temps) t.delete();
            if (q.path.startsWith(ctx.getCacheDir().getAbsolutePath() + "/share")) src.delete();
        }
    }

    /** Keeps the cloud tidy: files uploaded to the top level go into a folder for their kind. */
    public static String typeFolder(String name) {
        switch (Icons.forFile(name, mime(name))) {
            case "image": return "/ছবি"; case "video": return "/ভিডিও"; case "music": return "/অডিও";
            case "doc": return "/ডকুমেন্ট"; case "zip": return "/আর্কাইভ"; case "apk": return "/অ্যাপ"; default: return "/অন্যান্য";
        }
    }

    static File makeThumb(Context ctx, File src, String mime) {
        try {
            Bitmap b = null;
            if (mime.startsWith("image")) {
                BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeFile(src.getAbsolutePath(), o);
                int s = 1; while (o.outWidth / (s * 2) >= 320 && o.outHeight / (s * 2) >= 320) s *= 2;
                o = new BitmapFactory.Options(); o.inSampleSize = s; b = BitmapFactory.decodeFile(src.getAbsolutePath(), o);
            } else if (mime.startsWith("video")) {
                if (Build.VERSION.SDK_INT >= 29) b = ThumbnailUtils.createVideoThumbnail(src, new android.util.Size(320, 320), null);
                else b = ThumbnailUtils.createVideoThumbnail(src.getAbsolutePath(), MediaStore.Images.Thumbnails.MINI_KIND);
            }
            if (b == null) return null;
            float sc = 320f / Math.max(b.getWidth(), b.getHeight());
            if (sc < 1) b = Bitmap.createScaledBitmap(b, Math.max(1, (int) (b.getWidth() * sc)), Math.max(1, (int) (b.getHeight() * sc)), true);
            File t = new File(tmpDir(ctx, "up"), "t" + System.nanoTime() + ".jpg");
            try (FileOutputStream os = new FileOutputStream(t)) { b.compress(Bitmap.CompressFormat.JPEG, 82, os); }
            return t;
        } catch (Throwable e) { return null; }
    }

    // ------------------------------------------------------------------ sync (rebuild index from the channel)
    public static String sync(Context ctx, P prog) {
        Tg tg = Tg.get(ctx); Db db = Db.get(ctx);
        if (!tg.ready()) return L.t("লগইন নেই");
        long chat = tg.storageChat();
        if (chat == 0) return L.t("স্টোরেজ চ্যানেল পাওয়া যায়নি");
        HashMap<String, Db.F> map = new HashMap<>();
        HashMap<String, TreeMap<Integer, Long>> partsMap = new HashMap<>();
        long from = 0; int seen = 0;
        for (int page = 0; page < 2000; page++) {
            TdApi.SearchChatMessages s = new TdApi.SearchChatMessages();
            s.chatId = chat; s.query = ""; s.fromMessageId = from; s.offset = 0; s.limit = 100; s.filter = new TdApi.SearchMessagesFilterDocument();
            TdApi.Object r = tg.call(s, 60);
            if (!(r instanceof TdApi.FoundChatMessages)) {
                // fall back to plain history
                r = tg.call(new TdApi.GetChatHistory(chat, from, 0, 100, false), 60);
                if (!(r instanceof TdApi.Messages)) return r instanceof TdApi.Error ? ((TdApi.Error) r).message : L.t("সিঙ্ক ব্যর্থ");
                TdApi.Message[] ms = ((TdApi.Messages) r).messages;
                if (ms.length == 0) break;
                for (TdApi.Message m : ms) take(m, map, partsMap);
                from = ms[ms.length - 1].id; seen += ms.length;
            } else {
                TdApi.FoundChatMessages f = (TdApi.FoundChatMessages) r;
                for (TdApi.Message m : f.messages) take(m, map, partsMap);
                seen += f.messages.length;
                if (f.nextFromMessageId == 0 || f.messages.length == 0) break;
                from = f.nextFromMessageId;
            }
            prog.on(-1, L.t("সিঙ্ক হচ্ছে… ") + UI.bn(seen));
        }
        // also photos/videos/audio sent by hand from Telegram
        for (TdApi.SearchMessagesFilter flt : new TdApi.SearchMessagesFilter[]{new TdApi.SearchMessagesFilterPhotoAndVideo(), new TdApi.SearchMessagesFilterAudio()}) {
            from = 0;
            for (int page = 0; page < 500; page++) {
                TdApi.SearchChatMessages s = new TdApi.SearchChatMessages();
                s.chatId = chat; s.query = ""; s.fromMessageId = from; s.limit = 100; s.filter = flt;
                TdApi.Object r = tg.call(s, 60);
                if (!(r instanceof TdApi.FoundChatMessages)) break;
                TdApi.FoundChatMessages f = (TdApi.FoundChatMessages) r;
                for (TdApi.Message m : f.messages) take(m, map, partsMap);
                if (f.nextFromMessageId == 0 || f.messages.length == 0) break;
                from = f.nextFromMessageId;
            }
        }
        // keep folder colours, replace the files
        db.getWritableDatabase().beginTransaction();
        try {
            db.clearFiles();
            for (Map.Entry<String, Db.F> e : map.entrySet()) {
                Db.F f = e.getValue();
                TreeMap<Integer, Long> pm = partsMap.get(e.getKey());
                if (pm != null && pm.size() < f.parts) f.msgs = null; // incomplete upload, skip
                if (pm == null || f.msgs == null && f.parts > 1) continue;
                StringBuilder sb = new StringBuilder(); for (Long id : pm.values()) { if (sb.length() > 0) sb.append(','); sb.append(id); }
                f.msgs = sb.toString();
                db.putFile(f);
            }
            db.getWritableDatabase().setTransactionSuccessful();
        } finally { db.getWritableDatabase().endTransaction(); }
        db.backedFromFiles();
        new Prefs(ctx).put("lastSync", System.currentTimeMillis());
        return null;
    }

    static void take(TdApi.Message m, HashMap<String, Db.F> map, HashMap<String, TreeMap<Integer, Long>> partsMap) {
        TdApi.File df = Tg.docFile(m);
        if (df == null) return;
        Meta meta = Meta.parse(Tg.caption(m));
        String key;
        if (meta == null) { // a file added by hand from Telegram: show it under "/Telegram"
            String[] nm = Tg.nameMime(m);
            meta = new Meta(); meta.grp = "tg" + m.id; meta.name = nm[0] == null || nm[0].isEmpty() ? "file_" + m.id : nm[0]; meta.mime = nm[1];
            meta.folder = "/Telegram"; meta.size = df.size > 0 ? df.size : df.expectedSize;
        }
        key = meta.grp;
        Db.F f = map.get(key);
        if (f == null) {
            f = new Db.F(); f.grp = meta.grp; f.name = meta.name; f.folder = meta.folder; f.size = meta.size; f.mime = meta.mime;
            f.date = m.date * 1000L; f.star = meta.star; f.enc = meta.enc; f.parts = meta.parts; f.local = meta.local; f.hash = meta.hash; f.mtime = meta.mtime;
            f.msgs = "";
            map.put(key, f);
        }
        if (meta.part == 1) { if (Tg.thumbFile(m) != null) f.thumb = 1; f.star = meta.star; f.name = meta.name; f.folder = meta.folder; }
        TreeMap<Integer, Long> pm = partsMap.get(key);
        if (pm == null) { pm = new TreeMap<>(); partsMap.put(key, pm); }
        pm.put(meta.part, m.id);
    }

    // ------------------------------------------------------------------ fetch
    /** Downloads (joins, decrypts) a cloud file into dest. Returns null on success or an error. */
    public static String fetch(Context ctx, Db.F f, File dest, P prog) {
        Tg tg = Tg.get(ctx);
        if (!tg.ready()) return L.t("লগইন নেই");
        long chat = new Prefs(ctx).storageChat();
        long[] ids = f.msgIds();
        if (ids.length == 0) return L.t("ফাইলের তথ্য নেই");
        List<String> paths = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            TdApi.Object r = tg.call(new TdApi.GetMessage(chat, ids[i]), 30);
            if (!(r instanceof TdApi.Message)) return L.t("ক্লাউডে ফাইলটি নেই (মুছে গেছে?)");
            TdApi.File df = Tg.docFile((TdApi.Message) r);
            if (df == null) return L.t("ফাইল পাওয়া যায়নি");
            final int pi = i;
            String p = tg.download(df.id, (d, t) -> { if (t > 0) prog.on((pi + d / (float) t) / ids.length * (f.enc ? 0.85f : 0.97f), L.t("ডাউনলোড হচ্ছে…")); });
            if (p == null) return L.t("ডাউনলোড ব্যর্থ");
            paths.add(p);
        }
        try {
            dest.getParentFile().mkdirs();
            File joined;
            List<File> temps = new ArrayList<>();
            if (paths.size() == 1) joined = new File(paths.get(0));
            else {
                prog.on(0.86f, L.t("জোড়া লাগানো হচ্ছে…"));
                joined = new File(tmpDir(ctx, "dl"), f.grp + ".join"); temps.add(joined);
                try (OutputStream os = new BufferedOutputStream(new FileOutputStream(joined), 1 << 16)) {
                    byte[] b = new byte[1 << 16]; for (String p : paths) try (InputStream in = new FileInputStream(p)) { int n; while ((n = in.read(b)) > 0) os.write(b, 0, n); }
                }
            }
            if (f.enc || Crypt.isEncrypted(joined)) {
                String pass = new Prefs(ctx).encPass();
                if (pass.isEmpty()) return L.t("এই ফাইল এনক্রিপ্টেড। সেটিংসে পাসওয়ার্ড দিন।");
                prog.on(0.9f, L.t("ডিক্রিপ্ট হচ্ছে…"));
                try (OutputStream os = new BufferedOutputStream(new FileOutputStream(dest), 1 << 16)) { Crypt.decrypt(joined, os, pass); }
            } else copy(joined, dest);
            for (File t : temps) t.delete();
            prog.on(1, L.t("সম্পন্ন"));
            return null;
        } catch (Throwable t) { dest.delete(); return t.getMessage() == null ? t.toString() : t.getMessage(); }
    }

    public static void copy(File a, File b) throws IOException {
        try (InputStream in = new FileInputStream(a); OutputStream os = new FileOutputStream(b)) { byte[] buf = new byte[1 << 16]; int n; while ((n = in.read(buf)) > 0) os.write(buf, 0, n); }
    }

    /** Copies a finished download into the public Download/Meghghor folder. Returns the shown location. */
    public static String saveToDownloads(Context ctx, File f, String name, String mime) throws IOException {
        boolean direct = Build.VERSION.SDK_INT < 29 || (Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager());
        if (direct) {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Meghghor"); dir.mkdirs();
            File out = unique(dir, name); copy(f, out);
            try { android.media.MediaScannerConnection.scanFile(ctx, new String[]{out.getAbsolutePath()}, null, null); } catch (Exception ignored) {}
            return out.getAbsolutePath();
        }
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name); v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Meghghor");
        Uri u = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
        if (u == null) throw new IOException(L.t("সেভ করা যায়নি"));
        try (InputStream in = new FileInputStream(f); OutputStream os = ctx.getContentResolver().openOutputStream(u)) { byte[] b = new byte[1 << 16]; int n; while ((n = in.read(b)) > 0) os.write(b, 0, n); }
        return "Download/Meghghor/" + name;
    }
    static File unique(File dir, String name) {
        File f = new File(dir, name); int i = 1;
        int dot = name.lastIndexOf('.'); String base = dot > 0 ? name.substring(0, dot) : name, ext = dot > 0 ? name.substring(dot) : "";
        while (f.exists()) f = new File(dir, base + " (" + (i++) + ")" + ext);
        return f;
    }

    // ------------------------------------------------------------------ edit / delete
    /** Rewrites captions after rename / move / star so other devices see the change. */
    public static String saveMeta(Context ctx, Db.F f) {
        Tg tg = Tg.get(ctx); long chat = new Prefs(ctx).storageChat();
        long[] ids = f.msgIds();
        if (f.grp.startsWith("tg")) { Db.get(ctx).putFile(f); return null; } // hand-added file: keep locally
        for (int i = 0; i < ids.length; i++) {
            TdApi.EditMessageCaption e = new TdApi.EditMessageCaption();
            e.chatId = chat; e.messageId = ids[i]; e.caption = new TdApi.FormattedText(Meta.from(f, i + 1).caption(), new TdApi.TextEntity[0]);
            TdApi.Object r = tg.call(e, 30);
            if (r instanceof TdApi.Error) return ((TdApi.Error) r).message;
        }
        Db.get(ctx).putFile(f);
        return null;
    }

    /** Soft delete: moves files into the recycle bin (kept in Telegram, restorable). */
    public static String trash(Context ctx, List<Db.F> fs) {
        for (Db.F f : fs) { if (f.folder.startsWith("/.trash")) continue; f.folder = "/.trash" + f.folder; f.date = System.currentTimeMillis();
            String e = saveMeta(ctx, f); if (e != null) return e; }
        return null;
    }
    public static String restore(Context ctx, List<Db.F> fs) {
        for (Db.F f : fs) { if (!f.folder.startsWith("/.trash")) continue; f.folder = f.folder.substring(7); if (f.folder.isEmpty()) f.folder = "/";
            String e = saveMeta(ctx, f); if (e != null) return e; }
        return null;
    }

    public static String delete(Context ctx, List<Db.F> fs) {
        Tg tg = Tg.get(ctx); long chat = new Prefs(ctx).storageChat();
        List<Long> all = new ArrayList<>();
        for (Db.F f : fs) for (long id : f.msgIds()) all.add(id);
        for (int i = 0; i < all.size(); i += 100) {
            int end = Math.min(all.size(), i + 100); long[] ids = new long[end - i];
            for (int k = i; k < end; k++) ids[k - i] = all.get(k);
            TdApi.Object r = tg.call(new TdApi.DeleteMessages(chat, ids, true), 30);
            if (r instanceof TdApi.Error) return ((TdApi.Error) r).message;
        }
        Db db = Db.get(ctx);
        for (Db.F f : fs) { db.deleteFile(f.id); db.getWritableDatabase().delete("backed", "grp=?", new String[]{f.grp}); }
        return null;
    }

    /** Small thumbnail from Telegram for the cloud grid. */
    public static String thumb(Context ctx, Db.F f) {
        if (f.thumb == 0) return null;
        long[] ids = f.msgIds(); if (ids.length == 0) return null;
        Tg tg = Tg.get(ctx);
        if (!tg.ready()) return null;
        // file ids live only for one app run, so ask the message for its thumbnail each time
        TdApi.Object m = tg.call(new TdApi.GetMessage(new Prefs(ctx).storageChat(), ids[0]), 20);
        TdApi.File tf = m instanceof TdApi.Message ? Tg.thumbFile((TdApi.Message) m) : null;
        if (tf == null) return null;
        if (tf.local.isDownloadingCompleted) return tf.local.path;
        TdApi.Object r = tg.call(new TdApi.DownloadFile(tf.id, 1, 0, 0, true), 60);
        if (r instanceof TdApi.File && ((TdApi.File) r).local.isDownloadingCompleted) return ((TdApi.File) r).local.path;
        return null;
    }
}
