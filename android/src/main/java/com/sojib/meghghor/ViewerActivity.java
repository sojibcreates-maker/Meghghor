package com.sojib.meghghor;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.File;

/** Full-screen photo viewer: pinch to zoom, drag, double-tap. */
public class ViewerActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Th.load(this);
        String path = getIntent().getStringExtra("path");
        String name = getIntent().getStringExtra("name");
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        ZoomView zv = new ZoomView(this);
        root.addView(zv, new FrameLayout.LayoutParams(-1, -1));
        new Thread(() -> { Bitmap bm = Thumbs.decode(path, 2600); runOnUiThread(() -> { if (bm != null) zv.set(bm); else UI.toast(this, L.t("ছবি খোলা যায়নি")); }); }).start();

        LinearLayout bar = UI.row(this);
        bar.setPadding(UI.dp(this, 8), UI.dp(this, 36), UI.dp(this, 8), UI.dp(this, 8));
        bar.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xAA000000, 0x00000000}));
        View back = UI.iconBtn(this, "back", L.t("ফিরে যান"), 0xFFFFFFFF); back.setOnClickListener(v -> finish());
        bar.addView(back);
        TextView t = UI.text(this, name == null ? "" : name, 15, 0xFFFFFFFF, Th.bold); t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        bar.addView(t, UI.lpm(this, 0, UI.WC, 8, 0, 8, 0)); ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        View share = UI.iconBtn(this, "share", L.t("শেয়ার"), 0xFFFFFFFF);
        share.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND).setType(Cloud.mime(new File(path).getName()))
                    .putExtra(Intent.EXTRA_STREAM, ShareProvider.uri(new File(path))).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, L.t("শেয়ার করুন")));
        });
        bar.addView(share);
        root.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        setContentView(root);
    }

    static class ZoomView extends View {
        Bitmap bm; final Matrix m = new Matrix(); float base = 1; final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        final ScaleGestureDetector sg; final GestureDetector gd;
        ZoomView(android.content.Context c) {
            super(c);
            sg = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(ScaleGestureDetector d) {
                    float cur = scale(), f = d.getScaleFactor();
                    if (cur * f < base) f = base / cur; if (cur * f > base * 8) f = base * 8 / cur;
                    m.postScale(f, f, d.getFocusX(), d.getFocusY()); invalidate(); return true;
                }
            });
            gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) { m.postTranslate(-dx, -dy); invalidate(); return true; }
                @Override public boolean onDoubleTap(MotionEvent e) {
                    if (scale() > base * 1.2f) fit(); else { m.postScale(2.5f, 2.5f, e.getX(), e.getY()); invalidate(); } return true;
                }
            });
        }
        float scale() { float[] v = new float[9]; m.getValues(v); return v[0]; }
        void set(Bitmap b) { bm = b; fit(); }
        void fit() {
            if (bm == null || getWidth() == 0) { post(this::fit); return; }
            base = Math.min(getWidth() / (float) bm.getWidth(), getHeight() / (float) bm.getHeight());
            m.reset(); m.postScale(base, base); m.postTranslate((getWidth() - bm.getWidth() * base) / 2, (getHeight() - bm.getHeight() * base) / 2); invalidate();
        }
        @Override public boolean onTouchEvent(MotionEvent e) { sg.onTouchEvent(e); if (!sg.isInProgress()) gd.onTouchEvent(e); return true; }
        @Override protected void onDraw(Canvas c) { if (bm != null) c.drawBitmap(bm, m, p); }
    }
}
