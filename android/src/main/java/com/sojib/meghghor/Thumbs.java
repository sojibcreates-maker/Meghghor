package com.sojib.meghghor;

import android.content.ContentUris;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.LruCache;
import android.util.Size;
import android.widget.ImageView;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Background thumbnail loading with a memory cache. */
public class Thumbs {
    static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 8)) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    static final ExecutorService pool = Executors.newFixedThreadPool(3);
    static final ExecutorService cloudPool = Executors.newFixedThreadPool(2);
    static final Handler main = new Handler(Looper.getMainLooper());

    interface Loader { Bitmap load() throws Exception; }

    static void into(ImageView iv, String key, ExecutorService p, Loader l) {
        iv.setTag(key);
        Bitmap b = cache.get(key);
        if (b != null) { iv.setImageBitmap(b); return; }
        iv.setImageDrawable(null);
        p.execute(() -> {
            if (!key.equals(iv.getTag())) return;
            Bitmap bm = null;
            try { bm = l.load(); } catch (Throwable ignored) {}
            if (bm == null) return;
            cache.put(key, bm);
            final Bitmap fb = bm;
            main.post(() -> { if (key.equals(iv.getTag())) iv.setImageBitmap(fb); });
        });
    }

    /** MediaStore image or video by id. */
    public static void media(ImageView iv, Context c, long id, boolean video) {
        into(iv, "m" + id, pool, () -> {
            Uri u = ContentUris.withAppendedId(video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);
            if (Build.VERSION.SDK_INT >= 29) return c.getContentResolver().loadThumbnail(u, new Size(256, 256), null);
            return video ? MediaStore.Video.Thumbnails.getThumbnail(c.getContentResolver(), id, MediaStore.Video.Thumbnails.MINI_KIND, null)
                    : MediaStore.Images.Thumbnails.getThumbnail(c.getContentResolver(), id, MediaStore.Images.Thumbnails.MINI_KIND, null);
        });
    }

    /** A local file path (file manager). */
    public static void file(ImageView iv, File f) {
        into(iv, "f" + f.getAbsolutePath() + f.lastModified(), pool, () -> {
            String m = Cloud.mime(f.getName());
            if (m.startsWith("video")) {
                if (Build.VERSION.SDK_INT >= 29) return ThumbnailUtils.createVideoThumbnail(f, new Size(256, 256), null);
                return ThumbnailUtils.createVideoThumbnail(f.getAbsolutePath(), MediaStore.Images.Thumbnails.MINI_KIND);
            }
            return decode(f.getAbsolutePath(), 256);
        });
    }

    /** A cloud file's Telegram thumbnail. */
    public static void cloud(ImageView iv, Context c, Db.F f) {
        if (f.thumb == 0) { iv.setTag(null); iv.setImageDrawable(null); return; }
        into(iv, "c" + f.grp, cloudPool, () -> { String p = Cloud.thumb(c, f); return p == null ? null : decode(p, 320); });
    }

    public static Bitmap decode(String path, int max) {
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeFile(path, o);
        if (o.outWidth <= 0) return null;
        int s = 1; while (o.outWidth / (s * 2) >= max && o.outHeight / (s * 2) >= max) s *= 2;
        o = new BitmapFactory.Options(); o.inSampleSize = s;
        return BitmapFactory.decodeFile(path, o);
    }
}
