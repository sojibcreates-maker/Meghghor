package com.sojib.meghghor;

import android.content.Context;
import java.io.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES-256-CTR + HMAC-SHA256 file encryption (encrypt-then-MAC), streaming so big videos work.
 * File layout: "MGE1" | salt(16) | iv(16) | ciphertext | mac(32). Keys come from the password with PBKDF2 (120k rounds).
 */
public class Crypt {
    static final byte[] MAGIC = {'M', 'G', 'E', '1'};
    static final HashMap<String, byte[][]> keyCache = new HashMap<>();

    static synchronized byte[][] keys(String pass, byte[] salt) throws Exception {
        String k = pass.hashCode() + ":" + Arrays.toString(salt);
        byte[][] r = keyCache.get(k);
        if (r != null) return r;
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] all = f.generateSecret(new PBEKeySpec(pass.toCharArray(), salt, 120000, 512)).getEncoded();
        r = new byte[][]{Arrays.copyOfRange(all, 0, 32), Arrays.copyOfRange(all, 32, 64)};
        keyCache.put(k, r);
        return r;
    }

    /** One salt per install, so the slow key step runs once per session. */
    static byte[] salt(Context c) {
        Prefs p = new Prefs(c);
        String s = p.s("encSalt", "");
        if (s.isEmpty()) { byte[] b = new byte[16]; new SecureRandom().nextBytes(b); s = android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP); p.put("encSalt", s); }
        return android.util.Base64.decode(s, android.util.Base64.NO_WRAP);
    }

    public interface Prog { void on(long done); }

    public static void encrypt(Context ctx, InputStream in, File out, String pass, Prog prog) throws Exception {
        byte[] salt = salt(ctx), iv = new byte[16]; new SecureRandom().nextBytes(iv);
        byte[][] k = keys(pass, salt);
        Cipher c = Cipher.getInstance("AES/CTR/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(k[0], "AES"), new IvParameterSpec(iv));
        Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(k[1], "HmacSHA256"));
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(out), 1 << 16)) {
            os.write(MAGIC); os.write(salt); os.write(iv); mac.update(iv);
            byte[] buf = new byte[1 << 16]; int n; long done = 0;
            while ((n = in.read(buf)) > 0) {
                byte[] e = c.update(buf, 0, n);
                if (e != null) { mac.update(e); os.write(e); }
                done += n; if (prog != null) prog.on(done);
            }
            byte[] e = c.doFinal(); if (e != null && e.length > 0) { mac.update(e); os.write(e); }
            os.write(mac.doFinal());
        } finally { in.close(); }
    }

    public static boolean isEncrypted(File f) {
        try (FileInputStream in = new FileInputStream(f)) { byte[] m = new byte[4]; return in.read(m) == 4 && Arrays.equals(m, MAGIC); } catch (Exception e) { return false; }
    }

    /** Verifies the MAC first, then decrypts. Throws "wrong password" if it does not match. */
    public static void decrypt(File in, OutputStream out, String pass) throws Exception {
        long len = in.length();
        if (len < 68) throw new IOException(L.t("ফাইল নষ্ট"));
        byte[] salt = new byte[16], iv = new byte[16], tag = new byte[32];
        try (RandomAccessFile r = new RandomAccessFile(in, "r")) {
            byte[] m = new byte[4]; r.readFully(m); if (!Arrays.equals(m, MAGIC)) throw new IOException(L.t("এনক্রিপ্টেড ফাইল নয়"));
            r.readFully(salt); r.readFully(iv); r.seek(len - 32); r.readFully(tag);
        }
        byte[][] k = keys(pass, salt);
        Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(k[1], "HmacSHA256")); mac.update(iv);
        long body = len - 36 - 32;
        try (InputStream is = new BufferedInputStream(new FileInputStream(in), 1 << 16)) {
            skip(is, 36); byte[] buf = new byte[1 << 16]; long left = body; int n;
            while (left > 0 && (n = is.read(buf, 0, (int) Math.min(buf.length, left))) > 0) { mac.update(buf, 0, n); left -= n; }
        }
        if (!MessageDigest.isEqual(mac.doFinal(), tag)) throw new IOException(L.t("পাসওয়ার্ড ভুল বা ফাইল নষ্ট"));
        Cipher c = Cipher.getInstance("AES/CTR/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(k[0], "AES"), new IvParameterSpec(iv));
        try (InputStream is = new BufferedInputStream(new FileInputStream(in), 1 << 16)) {
            skip(is, 36); byte[] buf = new byte[1 << 16]; long left = body; int n;
            while (left > 0 && (n = is.read(buf, 0, (int) Math.min(buf.length, left))) > 0) { byte[] d = c.update(buf, 0, n); if (d != null) out.write(d); left -= n; }
            byte[] d = c.doFinal(); if (d != null) out.write(d);
        }
    }
    static void skip(InputStream is, long n) throws IOException { while (n > 0) { long s = is.skip(n); if (s <= 0) { if (is.read() < 0) return; s = 1; } n -= s; } }
}
