package com.sojib.meghghor;

import org.json.JSONObject;

/** File metadata kept in each Telegram message caption, so the cloud index can be rebuilt on any device. */
public class Meta {
    public String grp, name, folder = "/", mime = "", local = "", hash = "";
    public long size, mtime; public int part = 1, parts = 1; public boolean enc, star;

    public String caption() {
        try {
            JSONObject j = new JSONObject();
            j.put("g", grp); j.put("n", name); j.put("f", folder); j.put("s", size); j.put("m", mime);
            if (parts > 1) { j.put("i", part); j.put("c", parts); }
            if (enc) j.put("e", 1); if (star) j.put("st", 1); if (mtime > 0) j.put("t", mtime);
            if (local != null && !local.isEmpty() && local.length() < 300) j.put("l", local);
            if (hash != null && !hash.isEmpty()) j.put("h", hash);
            String head = (enc ? "🔒 " : "📄 ") + (name.length() > 120 ? name.substring(0, 120) + "…" : name) + (parts > 1 ? "  [" + part + "/" + parts + "]" : "");
            String cap = head + "\n📁 " + folder + "\n#mg " + j.toString();
            if (cap.length() > 1000) { j.remove("l"); cap = head + "\n#mg " + j.toString(); }
            return cap;
        } catch (Exception e) { return name; }
    }

    public static Meta parse(String caption) {
        if (caption == null) return null;
        int i = caption.indexOf("#mg {");
        if (i < 0) return null;
        try {
            JSONObject j = new JSONObject(caption.substring(i + 4));
            Meta m = new Meta();
            m.grp = j.getString("g"); m.name = j.optString("n", "file"); m.folder = j.optString("f", "/"); m.size = j.optLong("s");
            m.mime = j.optString("m", ""); m.part = j.optInt("i", 1); m.parts = j.optInt("c", 1); m.enc = j.optInt("e", 0) == 1;
            m.star = j.optInt("st", 0) == 1; m.mtime = j.optLong("t", 0); m.local = j.optString("l", ""); m.hash = j.optString("h", "");
            return m;
        } catch (Exception e) { return null; }
    }

    public static Meta from(Db.F f, int part) {
        Meta m = new Meta();
        m.grp = f.grp; m.name = f.name; m.folder = f.folder; m.size = f.size; m.mime = f.mime == null ? "" : f.mime; m.enc = f.enc; m.star = f.star;
        m.parts = f.parts; m.part = part; m.mtime = f.mtime; m.local = f.local; m.hash = f.hash;
        return m;
    }
}
