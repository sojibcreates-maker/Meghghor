package com.sojib.meghghor;

import android.graphics.*;

/** Line icons drawn with paths, crisp at any size and tinted by the theme. */
public class Icons {
    static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    static void sparkle(Path p, float cx, float cy, float r) {
        float k = r * 0.22f;
        p.moveTo(cx, cy - r); p.quadTo(cx + k * 0.3f, cy - k * 0.3f, cx + r, cy); p.quadTo(cx + k * 0.3f, cy + k * 0.3f, cx, cy + r);
        p.quadTo(cx - k * 0.3f, cy + k * 0.3f, cx - r, cy); p.quadTo(cx - k * 0.3f, cy - k * 0.3f, cx, cy - r); p.close();
    }

    public static void draw(Canvas c, String name, float cx, float cy, float s, int color) {
        p.reset(); p.setAntiAlias(true);
        p.setColor(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.085f);
        p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        float h = s / 2f;
        Path path = new Path();
        switch (name) {
            case "cloud": cloud(path, cx, cy, h); c.drawPath(path, p); break;
            case "cloudup": cloud(path, cx, cy, h); c.drawPath(path, p);
                c.drawLine(cx, cy + h * 0.45f, cx, cy - h * 0.1f, p); arrowHead(c, cx, cy - h * 0.12f, h * 0.22f, true); break;
            case "home":
                path.moveTo(cx - h * 0.8f, cy - h * 0.05f); path.lineTo(cx, cy - h * 0.8f); path.lineTo(cx + h * 0.8f, cy - h * 0.05f);
                path.moveTo(cx - h * 0.6f, cy - h * 0.2f); path.lineTo(cx - h * 0.6f, cy + h * 0.78f); path.lineTo(cx + h * 0.6f, cy + h * 0.78f); path.lineTo(cx + h * 0.6f, cy - h * 0.2f);
                c.drawPath(path, p); c.drawRoundRect(new RectF(cx - h * 0.2f, cy + h * 0.2f, cx + h * 0.2f, cy + h * 0.78f), h * 0.08f, h * 0.08f, p); break;
            case "gallery": case "image":
                c.drawRoundRect(new RectF(cx - h * 0.82f, cy - h * 0.68f, cx + h * 0.82f, cy + h * 0.68f), h * 0.2f, h * 0.2f, p);
                c.drawCircle(cx + h * 0.35f, cy - h * 0.25f, h * 0.14f, p);
                path.moveTo(cx - h * 0.82f, cy + h * 0.45f); path.lineTo(cx - h * 0.25f, cy - h * 0.1f); path.lineTo(cx + h * 0.2f, cy + h * 0.35f);
                path.lineTo(cx + h * 0.45f, cy + h * 0.12f); path.lineTo(cx + h * 0.82f, cy + h * 0.45f); c.drawPath(path, p); break;
            case "folder":
                path.moveTo(cx - h * 0.85f, cy + h * 0.7f); path.lineTo(cx - h * 0.85f, cy - h * 0.65f); path.lineTo(cx - h * 0.25f, cy - h * 0.65f);
                path.lineTo(cx - h * 0.08f, cy - h * 0.42f); path.lineTo(cx + h * 0.85f, cy - h * 0.42f); path.lineTo(cx + h * 0.85f, cy + h * 0.7f); path.close();
                c.drawPath(path, p); break;
            case "phone":
                c.drawRoundRect(new RectF(cx - h * 0.48f, cy - h * 0.85f, cx + h * 0.48f, cy + h * 0.85f), h * 0.16f, h * 0.16f, p);
                c.drawLine(cx - h * 0.12f, cy + h * 0.6f, cx + h * 0.12f, cy + h * 0.6f, p); break;
            case "gear":
                c.drawCircle(cx, cy, h * 0.26f, p); c.drawCircle(cx, cy, h * 0.58f, p);
                for (int i = 0; i < 8; i++) { double a = Math.PI * 2 * i / 8;
                    c.drawLine(cx + (float) Math.cos(a) * h * 0.6f, cy + (float) Math.sin(a) * h * 0.6f, cx + (float) Math.cos(a) * h * 0.86f, cy + (float) Math.sin(a) * h * 0.86f, p); }
                break;
            case "upload": c.drawLine(cx, cy + h * 0.4f, cx, cy - h * 0.7f, p); arrowHead(c, cx, cy - h * 0.72f, h * 0.35f, true);
                c.drawLine(cx - h * 0.75f, cy + h * 0.78f, cx + h * 0.75f, cy + h * 0.78f, p); break;
            case "download": c.drawLine(cx, cy - h * 0.75f, cx, cy + h * 0.35f, p); arrowHead(c, cx, cy + h * 0.37f, h * 0.35f, false);
                c.drawLine(cx - h * 0.75f, cy + h * 0.78f, cx + h * 0.75f, cy + h * 0.78f, p); break;
            case "ai": sparkle(path, cx - h * 0.12f, cy + h * 0.08f, h * 0.72f); sparkle(path, cx + h * 0.55f, cy - h * 0.55f, h * 0.3f);
                p.setStyle(Paint.Style.FILL); c.drawPath(path, p); break;
            case "note": c.drawRoundRect(new RectF(cx - h * 0.65f, cy - h * 0.8f, cx + h * 0.65f, cy + h * 0.8f), h * 0.18f, h * 0.18f, p);
                for (int k = 0; k < 3; k++) c.drawLine(cx - h * 0.35f, cy - h * 0.35f + k * h * 0.35f, cx + (k == 2 ? h * 0.05f : h * 0.35f), cy - h * 0.35f + k * h * 0.35f, p); break;
            case "lang": c.drawCircle(cx, cy, h * 0.8f, p); c.drawLine(cx - h * 0.8f, cy, cx + h * 0.8f, cy, p);
                c.drawOval(new RectF(cx - h * 0.35f, cy - h * 0.8f, cx + h * 0.35f, cy + h * 0.8f), p); break;
            case "clock": c.drawCircle(cx, cy, h * 0.8f, p); c.drawLine(cx, cy, cx, cy - h * 0.45f, p); c.drawLine(cx, cy, cx + h * 0.32f, cy + h * 0.2f, p); break;
            case "slides": c.drawRoundRect(new RectF(cx - h * 0.85f, cy - h * 0.6f, cx + h * 0.85f, cy + h * 0.45f), h * 0.16f, h * 0.16f, p);
                c.drawCircle(cx - h * 0.3f, cy + h * 0.8f, h * 0.08f, p); c.drawCircle(cx, cy + h * 0.8f, h * 0.08f, p); c.drawCircle(cx + h * 0.3f, cy + h * 0.8f, h * 0.08f, p); break;
            case "star": star(path, cx, cy, h * 0.9f); c.drawPath(path, p); break;
            case "starf": star(path, cx, cy, h * 0.9f); p.setStyle(Paint.Style.FILL); c.drawPath(path, p); break;
            case "search": c.drawCircle(cx - h * 0.15f, cy - h * 0.15f, h * 0.5f, p); c.drawLine(cx + h * 0.22f, cy + h * 0.22f, cx + h * 0.75f, cy + h * 0.75f, p); break;
            case "plus": c.drawLine(cx - h * 0.65f, cy, cx + h * 0.65f, cy, p); c.drawLine(cx, cy - h * 0.65f, cx, cy + h * 0.65f, p); break;
            case "close": c.drawLine(cx - h * 0.55f, cy - h * 0.55f, cx + h * 0.55f, cy + h * 0.55f, p); c.drawLine(cx + h * 0.55f, cy - h * 0.55f, cx - h * 0.55f, cy + h * 0.55f, p); break;
            case "check": path.moveTo(cx - h * 0.62f, cy + h * 0.02f); path.lineTo(cx - h * 0.18f, cy + h * 0.45f); path.lineTo(cx + h * 0.65f, cy - h * 0.45f); c.drawPath(path, p); break;
            case "trash":
                c.drawLine(cx - h * 0.75f, cy - h * 0.55f, cx + h * 0.75f, cy - h * 0.55f, p);
                c.drawLine(cx - h * 0.25f, cy - h * 0.55f, cx - h * 0.2f, cy - h * 0.8f, p); c.drawLine(cx - h * 0.2f, cy - h * 0.8f, cx + h * 0.2f, cy - h * 0.8f, p); c.drawLine(cx + h * 0.2f, cy - h * 0.8f, cx + h * 0.25f, cy - h * 0.55f, p);
                path.moveTo(cx - h * 0.58f, cy - h * 0.55f); path.lineTo(cx - h * 0.48f, cy + h * 0.8f); path.lineTo(cx + h * 0.48f, cy + h * 0.8f); path.lineTo(cx + h * 0.58f, cy - h * 0.55f); c.drawPath(path, p);
                c.drawLine(cx - h * 0.15f, cy - h * 0.2f, cx - h * 0.15f, cy + h * 0.45f, p); c.drawLine(cx + h * 0.15f, cy - h * 0.2f, cx + h * 0.15f, cy + h * 0.45f, p); break;
            case "share":
                c.drawCircle(cx + h * 0.5f, cy - h * 0.55f, h * 0.2f, p); c.drawCircle(cx - h * 0.5f, cy, h * 0.2f, p); c.drawCircle(cx + h * 0.5f, cy + h * 0.55f, h * 0.2f, p);
                c.drawLine(cx - h * 0.32f, cy - h * 0.1f, cx + h * 0.32f, cy - h * 0.46f, p); c.drawLine(cx - h * 0.32f, cy + h * 0.1f, cx + h * 0.32f, cy + h * 0.46f, p); break;
            case "lock":
                c.drawRoundRect(new RectF(cx - h * 0.62f, cy - h * 0.12f, cx + h * 0.62f, cy + h * 0.8f), h * 0.15f, h * 0.15f, p);
                c.drawArc(new RectF(cx - h * 0.38f, cy - h * 0.8f, cx + h * 0.38f, cy + h * 0.05f), 180, 180, false, p);
                c.drawLine(cx - h * 0.38f, cy - h * 0.38f, cx - h * 0.38f, cy - h * 0.12f, p); c.drawLine(cx + h * 0.38f, cy - h * 0.38f, cx + h * 0.38f, cy - h * 0.12f, p);
                c.drawLine(cx, cy + h * 0.22f, cx, cy + h * 0.45f, p); break;
            case "shield":
                path.moveTo(cx, cy - h * 0.85f); path.lineTo(cx + h * 0.7f, cy - h * 0.55f); path.cubicTo(cx + h * 0.7f, cy + h * 0.25f, cx + h * 0.35f, cy + h * 0.65f, cx, cy + h * 0.85f);
                path.cubicTo(cx - h * 0.35f, cy + h * 0.65f, cx - h * 0.7f, cy + h * 0.25f, cx - h * 0.7f, cy - h * 0.55f); path.close(); c.drawPath(path, p);
                path.reset(); path.moveTo(cx - h * 0.3f, cy); path.lineTo(cx - h * 0.05f, cy + h * 0.25f); path.lineTo(cx + h * 0.35f, cy - h * 0.2f); c.drawPath(path, p); break;
            case "more": p.setStyle(Paint.Style.FILL); for (int i = -1; i <= 1; i++) c.drawCircle(cx, cy + i * h * 0.55f, h * 0.11f, p); break;
            case "back": path.moveTo(cx + h * 0.2f, cy - h * 0.6f); path.lineTo(cx - h * 0.4f, cy); path.lineTo(cx + h * 0.2f, cy + h * 0.6f); c.drawPath(path, p); break;
            case "next": path.moveTo(cx - h * 0.2f, cy - h * 0.6f); path.lineTo(cx + h * 0.4f, cy); path.lineTo(cx - h * 0.2f, cy + h * 0.6f); c.drawPath(path, p); break;
            case "file": case "doc":
                path.moveTo(cx - h * 0.6f, cy - h * 0.85f); path.lineTo(cx + h * 0.2f, cy - h * 0.85f); path.lineTo(cx + h * 0.6f, cy - h * 0.45f);
                path.lineTo(cx + h * 0.6f, cy + h * 0.85f); path.lineTo(cx - h * 0.6f, cy + h * 0.85f); path.close(); c.drawPath(path, p);
                if (name.equals("doc")) { c.drawLine(cx - h * 0.3f, cy - h * 0.05f, cx + h * 0.3f, cy - h * 0.05f, p); c.drawLine(cx - h * 0.3f, cy + h * 0.3f, cx + h * 0.3f, cy + h * 0.3f, p); }
                break;
            case "video":
                c.drawRoundRect(new RectF(cx - h * 0.82f, cy - h * 0.6f, cx + h * 0.82f, cy + h * 0.6f), h * 0.2f, h * 0.2f, p);
                path.moveTo(cx - h * 0.2f, cy - h * 0.3f); path.lineTo(cx + h * 0.35f, cy); path.lineTo(cx - h * 0.2f, cy + h * 0.3f); path.close();
                p.setStyle(Paint.Style.FILL); c.drawPath(path, p); break;
            case "play": path.moveTo(cx - h * 0.4f, cy - h * 0.6f); path.lineTo(cx + h * 0.6f, cy); path.lineTo(cx - h * 0.4f, cy + h * 0.6f); path.close();
                p.setStyle(Paint.Style.FILL); c.drawPath(path, p); break;
            case "music":
                c.drawCircle(cx - h * 0.4f, cy + h * 0.5f, h * 0.25f, p); c.drawCircle(cx + h * 0.45f, cy + h * 0.35f, h * 0.25f, p);
                c.drawLine(cx - h * 0.15f, cy + h * 0.5f, cx - h * 0.15f, cy - h * 0.6f, p); c.drawLine(cx + h * 0.7f, cy + h * 0.35f, cx + h * 0.7f, cy - h * 0.8f, p);
                c.drawLine(cx - h * 0.15f, cy - h * 0.6f, cx + h * 0.7f, cy - h * 0.8f, p); break;
            case "zip":
                c.drawRoundRect(new RectF(cx - h * 0.65f, cy - h * 0.85f, cx + h * 0.65f, cy + h * 0.85f), h * 0.15f, h * 0.15f, p);
                for (int i = 0; i < 4; i++) c.drawLine(cx - h * 0.05f + (i % 2) * h * 0.12f, cy - h * 0.75f + i * h * 0.22f, cx + h * 0.07f + (i % 2) * h * 0.12f, cy - h * 0.75f + i * h * 0.22f, p);
                c.drawRoundRect(new RectF(cx - h * 0.12f, cy + h * 0.2f, cx + h * 0.24f, cy + h * 0.5f), h * 0.05f, h * 0.05f, p); break;
            case "apk":
                c.drawArc(new RectF(cx - h * 0.65f, cy - h * 0.55f, cx + h * 0.65f, cy + h * 0.65f), 180, 180, false, p);
                c.drawLine(cx - h * 0.65f, cy + h * 0.05f, cx + h * 0.65f, cy + h * 0.05f, p);
                c.drawLine(cx - h * 0.35f, cy - h * 0.45f, cx - h * 0.55f, cy - h * 0.8f, p); c.drawLine(cx + h * 0.35f, cy - h * 0.45f, cx + h * 0.55f, cy - h * 0.8f, p);
                p.setStyle(Paint.Style.FILL); c.drawCircle(cx - h * 0.25f, cy - h * 0.2f, h * 0.07f, p); c.drawCircle(cx + h * 0.25f, cy - h * 0.2f, h * 0.07f, p); break;
            case "refresh": case "sync":
                c.drawArc(new RectF(cx - h * 0.7f, cy - h * 0.7f, cx + h * 0.7f, cy + h * 0.7f), 200, 250, false, p);
                arrowHead(c, cx + h * 0.66f, cy - h * 0.25f, h * 0.28f, true); break;
            case "broom":
                c.drawLine(cx + h * 0.75f, cy - h * 0.8f, cx + h * 0.05f, cy + h * 0.05f, p);
                path.moveTo(cx - h * 0.1f, cy - h * 0.1f); path.lineTo(cx + h * 0.25f, cy + h * 0.25f); path.lineTo(cx - h * 0.25f, cy + h * 0.85f); path.lineTo(cx - h * 0.85f, cy + h * 0.25f); path.close(); c.drawPath(path, p); break;
            case "copy":
                c.drawRoundRect(new RectF(cx - h * 0.35f, cy - h * 0.35f, cx + h * 0.75f, cy + h * 0.75f), h * 0.15f, h * 0.15f, p);
                path.moveTo(cx - h * 0.75f, cy + h * 0.35f); path.lineTo(cx - h * 0.75f, cy - h * 0.75f); path.lineTo(cx + h * 0.35f, cy - h * 0.75f); c.drawPath(path, p); break;
            case "move": folderPath(path, cx, cy, h); c.drawPath(path, p); c.drawLine(cx - h * 0.35f, cy + h * 0.15f, cx + h * 0.3f, cy + h * 0.15f, p); arrowHead(c, cx + h * 0.32f, cy + h * 0.15f, h * 0.22f, false, true); break;
            case "edit":
                path.moveTo(cx - h * 0.7f, cy + h * 0.75f); path.lineTo(cx - h * 0.62f, cy + h * 0.35f); path.lineTo(cx + h * 0.4f, cy - h * 0.68f); path.lineTo(cx + h * 0.72f, cy - h * 0.36f);
                path.lineTo(cx - h * 0.3f, cy + h * 0.67f); path.close(); c.drawPath(path, p); break;
            case "wifi":
                c.drawArc(new RectF(cx - h * 0.85f, cy - h * 0.5f, cx + h * 0.85f, cy + h * 1.2f), 225, 90, false, p);
                c.drawArc(new RectF(cx - h * 0.5f, cy - h * 0.1f, cx + h * 0.5f, cy + h * 0.9f), 225, 90, false, p);
                p.setStyle(Paint.Style.FILL); c.drawCircle(cx, cy + h * 0.6f, h * 0.12f, p); break;
            case "bolt": path.moveTo(cx + h * 0.15f, cy - h * 0.85f); path.lineTo(cx - h * 0.5f, cy + h * 0.1f); path.lineTo(cx, cy + h * 0.1f); path.lineTo(cx - h * 0.15f, cy + h * 0.85f);
                path.lineTo(cx + h * 0.5f, cy - h * 0.1f); path.lineTo(cx, cy - h * 0.1f); path.close(); c.drawPath(path, p); break;
            case "grid": for (int i = 0; i < 4; i++) { float x = cx + (i % 2 == 0 ? -1 : 1) * h * 0.42f, y = cy + (i < 2 ? -1 : 1) * h * 0.42f;
                c.drawRoundRect(new RectF(x - h * 0.3f, y - h * 0.3f, x + h * 0.3f, y + h * 0.3f), h * 0.1f, h * 0.1f, p); } break;
            case "list": for (int i = -1; i <= 1; i++) { c.drawLine(cx - h * 0.35f, cy + i * h * 0.5f, cx + h * 0.75f, cy + i * h * 0.5f, p); c.drawPoint(cx - h * 0.72f, cy + i * h * 0.5f, p); } break;
            case "key": c.drawCircle(cx - h * 0.42f, cy + h * 0.2f, h * 0.32f, p); c.drawLine(cx - h * 0.18f, cy - h * 0.02f, cx + h * 0.7f, cy - h * 0.75f, p);
                c.drawLine(cx + h * 0.4f, cy - h * 0.5f, cx + h * 0.6f, cy - h * 0.3f, p); break;
            case "eye": c.drawArc(new RectF(cx - h * 0.9f, cy - h * 0.6f, cx + h * 0.9f, cy + h * 0.9f), 200, 140, false, p);
                c.drawArc(new RectF(cx - h * 0.9f, cy - h * 0.9f, cx + h * 0.9f, cy + h * 0.6f), 20, 140, false, p); c.drawCircle(cx, cy, h * 0.25f, p); break;
            case "dup": c.drawRoundRect(new RectF(cx - h * 0.8f, cy - h * 0.55f, cx + h * 0.15f, cy + h * 0.55f), h * 0.12f, h * 0.12f, p);
                c.drawRoundRect(new RectF(cx - h * 0.15f, cy - h * 0.55f, cx + h * 0.8f, cy + h * 0.55f), h * 0.12f, h * 0.12f, p); break;
            case "palette": c.drawCircle(cx, cy, h * 0.8f, p); p.setStyle(Paint.Style.FILL);
                c.drawCircle(cx - h * 0.35f, cy - h * 0.15f, h * 0.12f, p); c.drawCircle(cx, cy - h * 0.45f, h * 0.12f, p); c.drawCircle(cx + h * 0.38f, cy - h * 0.15f, h * 0.12f, p); break;
            case "pie": c.drawCircle(cx, cy, h * 0.8f, p); c.drawLine(cx, cy, cx, cy - h * 0.8f, p); c.drawLine(cx, cy, cx + h * 0.7f, cy + h * 0.38f, p); break;
            case "logout": c.drawLine(cx - h * 0.1f, cy, cx + h * 0.75f, cy, p); arrowHead(c, cx + h * 0.77f, cy, h * 0.28f, false, true);
                path.moveTo(cx + h * 0.2f, cy - h * 0.8f); path.lineTo(cx - h * 0.75f, cy - h * 0.8f); path.lineTo(cx - h * 0.75f, cy + h * 0.8f); path.lineTo(cx + h * 0.2f, cy + h * 0.8f); c.drawPath(path, p); break;
            case "info": c.drawCircle(cx, cy, h * 0.82f, p); c.drawLine(cx, cy - h * 0.05f, cx, cy + h * 0.45f, p); p.setStyle(Paint.Style.FILL); c.drawCircle(cx, cy - h * 0.35f, h * 0.08f, p); break;
            case "pause": c.drawLine(cx - h * 0.3f, cy - h * 0.6f, cx - h * 0.3f, cy + h * 0.6f, p); c.drawLine(cx + h * 0.3f, cy - h * 0.6f, cx + h * 0.3f, cy + h * 0.6f, p); break;
            case "sort": c.drawLine(cx - h * 0.7f, cy - h * 0.5f, cx + h * 0.7f, cy - h * 0.5f, p); c.drawLine(cx - h * 0.45f, cy, cx + h * 0.45f, cy, p); c.drawLine(cx - h * 0.2f, cy + h * 0.5f, cx + h * 0.2f, cy + h * 0.5f, p); break;
            case "select": c.drawRoundRect(new RectF(cx - h * 0.75f, cy - h * 0.75f, cx + h * 0.75f, cy + h * 0.75f), h * 0.22f, h * 0.22f, p);
                path.moveTo(cx - h * 0.38f, cy); path.lineTo(cx - h * 0.08f, cy + h * 0.3f); path.lineTo(cx + h * 0.42f, cy - h * 0.3f); c.drawPath(path, p); break;
            case "telegram":
                path.moveTo(cx - h * 0.85f, cy - h * 0.05f); path.lineTo(cx + h * 0.8f, cy - h * 0.7f); path.lineTo(cx + h * 0.5f, cy + h * 0.75f);
                path.lineTo(cx - h * 0.05f, cy + h * 0.3f); path.close(); c.drawPath(path, p); c.drawLine(cx - h * 0.05f, cy + h * 0.3f, cx + h * 0.55f, cy - h * 0.4f, p); break;
            default: c.drawCircle(cx, cy, h * 0.6f, p);
        }
    }

    static void arrowHead(Canvas c, float x, float y, float s, boolean up) { arrowHead(c, x, y, s, up, false); }
    static void arrowHead(Canvas c, float x, float y, float s, boolean up, boolean horiz) {
        Path a = new Path();
        if (horiz) { a.moveTo(x - s, y - s); a.lineTo(x, y); a.lineTo(x - s, y + s); }
        else if (up) { a.moveTo(x - s, y + s); a.lineTo(x, y); a.lineTo(x + s, y + s); }
        else { a.moveTo(x - s, y - s); a.lineTo(x, y); a.lineTo(x + s, y - s); }
        c.drawPath(a, p);
    }
    static void cloud(Path path, float cx, float cy, float h) {
        path.moveTo(cx - h * 0.55f, cy + h * 0.6f);
        path.cubicTo(cx - h * 1.05f, cy + h * 0.6f, cx - h * 1.05f, cy - h * 0.15f, cx - h * 0.5f, cy - h * 0.12f);
        path.cubicTo(cx - h * 0.45f, cy - h * 0.75f, cx + h * 0.35f, cy - h * 0.8f, cx + h * 0.45f, cy - h * 0.2f);
        path.cubicTo(cx + h * 1.0f, cy - h * 0.2f, cx + h * 1.0f, cy + h * 0.6f, cx + h * 0.5f, cy + h * 0.6f);
        path.close();
    }
    static void folderPath(Path path, float cx, float cy, float h) {
        path.moveTo(cx - h * 0.85f, cy + h * 0.7f); path.lineTo(cx - h * 0.85f, cy - h * 0.65f); path.lineTo(cx - h * 0.25f, cy - h * 0.65f);
        path.lineTo(cx - h * 0.08f, cy - h * 0.42f); path.lineTo(cx + h * 0.85f, cy - h * 0.42f); path.lineTo(cx + h * 0.85f, cy + h * 0.7f); path.close();
    }
    static void star(Path path, float cx, float cy, float r) {
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5; float rr = i % 2 == 0 ? r : r * 0.45f;
            float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
    }

    /** Icon name for a file by its name / mime. */
    public static String forFile(String name, String mime) {
        String n = name == null ? "" : name.toLowerCase();
        if (mime == null) mime = "";
        if (mime.startsWith("image") || n.matches(".*\\.(jpg|jpeg|png|gif|webp|heic|bmp)$")) return "image";
        if (mime.startsWith("video") || n.matches(".*\\.(mp4|mkv|avi|mov|3gp|webm)$")) return "video";
        if (mime.startsWith("audio") || n.matches(".*\\.(mp3|m4a|wav|ogg|opus|aac|flac|amr)$")) return "music";
        if (n.matches(".*\\.(zip|rar|7z|tar|gz|tgz|bz2|xz)$")) return "zip";
        if (n.endsWith(".apk") || n.endsWith(".apks") || n.endsWith(".xapk")) return "apk";
        if (n.matches(".*\\.(pdf|doc|docx|txt|xls|xlsx|ppt|pptx|csv|md|json)$")) return "doc";
        return "file";
    }
    public static int colorFor(String icon) {
        switch (icon) {
            case "image": return 0xFF3B82F6; case "video": return 0xFFE5484D; case "music": return 0xFF9A6B3F;
            case "zip": return 0xFF8B5CF6; case "apk": return 0xFF16A34A; case "doc": return 0xFF0E9488; default: return 0xFF6B7280;
        }
    }
}
