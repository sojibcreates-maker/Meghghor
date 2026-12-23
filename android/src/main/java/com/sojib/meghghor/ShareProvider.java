package com.sojib.meghghor;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Hands files to other apps (open with, share) without exposing raw paths. */
public class ShareProvider extends ContentProvider {
    public static final String AUTH = "com.sojib.meghghor.files";
    public static Uri uri(File f) { return new Uri.Builder().scheme("content").authority(AUTH).appendPath("f").appendPath(f.getAbsolutePath().substring(1)).build(); }
    // appendPath encodes slashes; decode on the way back
    static File file(Uri u) { String p = u.getPath(); if (p == null) return null; return new File(p.substring(2)); }

    @Override public boolean onCreate() { return true; }
    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = file(uri); if (f == null || !f.exists()) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri, String[] proj, String sel, String[] args, String sort) {
        File f = file(uri); MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        if (f != null) c.addRow(new Object[]{f.getName(), f.length()});
        return c;
    }
    @Override public String getType(Uri uri) { File f = file(uri); return f == null ? null : Cloud.mime(f.getName()); }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
    static Context ctx;
}
