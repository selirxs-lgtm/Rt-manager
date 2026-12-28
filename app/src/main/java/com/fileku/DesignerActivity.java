package com.fileku;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.util.*;

/** Mode Desain: susun komponen dengan cara ditarik (drag), mirip kanvas UI Sketchware. */
public class DesignerActivity extends Activity {
    private File file;
    private LayoutXml.Doc doc;
    private FrameLayout canvas;
    private int addCounter;
    private float density;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        file = new File(getIntent().getStringExtra("path"));
        density = getResources().getDisplayMetrics().density;
        LinearLayout root = Ui.column(this);
        LinearLayout bar = Ui.bar(this, root);
        Ui.button(this, bar, "+Teks", () -> addComp("TextView"));
        Ui.button(this, bar, "+Tombol", () -> addComp("Button"));
        Ui.button(this, bar, "+Input", () -> addComp("EditText"));
        Ui.button(this, bar, "+Gambar", () -> addComp("ImageView"));
        Ui.button(this, bar, "+Kotak", () -> addComp("View"));
        Ui.button(this, bar, "Latar", this::editBackground);
        Ui.accentButton(this, bar, "Simpan", this::save);
        Theme.staggerChildren(bar);

        TextView hint = new TextView(this);
        hint.setText("Tarik komponen untuk pindah. Ketuk untuk atur. Tahan untuk hapus.");
        hint.setTextColor(Theme.TEXT_DIM);
        hint.setTextSize(12);
        hint.setPadding(Theme.dp(this, 16), Theme.dp(this, 8), Theme.dp(this, 16), Theme.dp(this, 4));
        root.addView(hint);

        FrameLayout stage = new FrameLayout(this);
        canvas = new FrameLayout(this);
        stage.addView(canvas, new FrameLayout.LayoutParams(-1, -1));
        root.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        Ui.work(this, "Membuka layout...", () -> { doc = LayoutXml.load(file); return ""; }, r -> rebuild());
    }

    private void rebuild() {
        canvas.removeAllViews();
        try { canvas.setBackgroundColor(Color.parseColor(doc.background)); } catch (Exception ignored) { }
        for (Comp c : doc.comps) canvas.addView(buildView(c));
    }

    private String nextId(String base) {
        if (!exists(base)) return base;
        for (int i = 2; ; i++) if (!exists(base + i)) return base + i;
    }

    private boolean exists(String id) {
        for (Comp c : doc.comps) if (c.id.equals(id)) return true;
        return false;
    }

    private void addComp(String tag) {
        String base = tag.equals("TextView") ? "teks" : tag.equals("Button") ? "tombol" : tag.equals("EditText") ? "input"
                : tag.equals("ImageView") ? "gambar" : "kotak";
        int x = 40 + (addCounter % 5) * 24, y = 120 + (addCounter % 8) * 28;
        addCounter++;
        Comp c = new Comp(tag, nextId(base), x, y);
        if (tag.equals("TextView")) c.text = "Teks";
        if (tag.equals("Button")) c.text = "Tombol";
        if (tag.equals("EditText")) c.text = "";
        doc.comps.add(c);
        canvas.addView(buildView(c));
    }

    private View buildView(final Comp c) {
        View v;
        switch (c.tag) {
            case "TextView": { TextView t = new TextView(this); t.setText(c.text); t.setTextSize(c.textSize);
                try { t.setTextColor(Color.parseColor(c.textColor)); } catch (Exception ignored) { } v = t; break; }
            case "Button": { Button t = new Button(this); t.setText(c.text); t.setAllCaps(false); t.setTextSize(c.textSize);
                try { t.setTextColor(Color.parseColor(c.textColor)); } catch (Exception ignored) { }
                t.setBackground(Theme.pill(this, Theme.SURFACE_ALT, 0x40FFFFFF)); v = t; break; }
            case "EditText": { EditText t = new EditText(this); t.setText(c.text); t.setTextSize(c.textSize); t.setHint("input");
                try { t.setTextColor(Color.parseColor(c.textColor)); } catch (Exception ignored) { } v = t; break; }
            case "ImageView": { ImageView t = new ImageView(this);
                int id = getResources().getIdentifier(c.icon, "drawable", "android");
                if (id != 0) t.setImageResource(id); v = t; break; }
            default: { View t = new View(this); v = t; }
        }
        if (!c.bg.isEmpty() || c.tag.equals("View")) {
            GradientDrawable box = new GradientDrawable();
            box.setColor(c.bg.isEmpty() ? Color.TRANSPARENT : safe(c.bg, Color.TRANSPARENT));
            if (c.tag.equals("View")) box.setCornerRadius(Theme.dp(this, 6));
            v.setBackground(box);
        }
        v.setPadding(Theme.dp(this, 4), Theme.dp(this, 4), Theme.dp(this, 4), Theme.dp(this, 4));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                c.w == -2 ? -2 : toPx(c.w), c.h == -2 ? -2 : toPx(c.h));
        lp.leftMargin = toPx(c.x);
        lp.topMargin = toPx(c.y);
        v.setLayoutParams(lp);
        attachDrag(v, c);
        return v;
    }

    private static int safe(String hex, int fallback) {
        try { return Color.parseColor(hex); } catch (Exception e) { return fallback; }
    }

    private int toPx(int dp) { return Math.round(dp * density); }
    private int toDp(int px) { return Math.round(px / density); }

    @SuppressWarnings("ClickableViewAccessibility")
    private void attachDrag(final View v, final Comp c) {
        final float[] start = new float[2];
        final int[] startMargin = new int[2];
        final boolean[] moved = {false};
        v.setOnTouchListener((view, e) -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) v.getLayoutParams();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    start[0] = e.getRawX(); start[1] = e.getRawY();
                    startMargin[0] = lp.leftMargin; startMargin[1] = lp.topMargin;
                    moved[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    int dx = (int) (e.getRawX() - start[0]), dy = (int) (e.getRawY() - start[1]);
                    if (Math.abs(dx) > Theme.dp(this, 6) || Math.abs(dy) > Theme.dp(this, 6)) moved[0] = true;
                    lp.leftMargin = Math.max(0, startMargin[0] + dx);
                    lp.topMargin = Math.max(0, startMargin[1] + dy);
                    v.setLayoutParams(lp);
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    if (!moved[0]) { editProps(c); return true; }
                    c.x = toDp(lp.leftMargin);
                    c.y = toDp(lp.topMargin);
                    return true;
                default:
                    return false;
            }
        });
        v.setOnLongClickListener(view -> { Ui.confirm(this, "Hapus " + c.id + "?", () -> { doc.comps.remove(c); rebuild(); }); return true; });
    }

    private void editBackground() {
        Ui.pickColor(this, doc.background, hex -> { doc.background = hex; canvas.setBackgroundColor(Color.parseColor(hex)); });
    }

    private void editProps(final Comp c) {
        LinearLayout box = Ui.column(this);
        box.setBackground(Theme.card(this));
        int pad = Theme.dp(this, 20);
        box.setPadding(pad, pad, pad, Theme.dp(this, 6));
        TextView title = new TextView(this);
        title.setText(c.tag + " \u2022 " + c.id);
        title.setTextColor(Theme.TEXT);
        title.setTextSize(17);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setPadding(0, 0, 0, Theme.dp(this, 10));
        box.addView(title);

        final EditText idField = field(box, "ID (dipakai di Mode Blok)", c.id);
        EditText textField = null, sizeField = null, wField = null, hField = null;
        if (!c.tag.equals("View") && !c.tag.equals("ImageView")) textField = field(box, "Teks", c.text);
        if (!c.tag.equals("View") && !c.tag.equals("ImageView")) sizeField = field(box, "Ukuran teks (sp)", String.valueOf(c.textSize));
        if (c.tag.equals("View") || c.tag.equals("ImageView")) { wField = field(box, "Lebar (dp)", String.valueOf(c.w)); hField = field(box, "Tinggi (dp)", String.valueOf(c.h)); }

        LinearLayout colorRow = new LinearLayout(this);
        if (!c.tag.equals("View") && !c.tag.equals("ImageView"))
            Ui.button(this, colorRow, "Warna teks", () -> Ui.pickColor(this, c.textColor, hex -> { c.textColor = hex; rebuild(); }));
        Ui.button(this, colorRow, "Warna latar", () -> Ui.pickColor(this, c.bg.isEmpty() ? "#000000" : c.bg, hex -> { c.bg = hex; rebuild(); }));
        Ui.button(this, colorRow, "Hapus warna latar", () -> { c.bg = ""; rebuild(); });
        if (c.tag.equals("ImageView")) Ui.button(this, colorRow, "Pilih ikon", () -> Ui.menu(this, "Ikon", LayoutXml.ICONS, (d, w) -> { c.icon = LayoutXml.ICONS[w]; rebuild(); }));
        box.addView(colorRow);

        final EditText textF = textField, sizeF = sizeField, wF = wField, hF = hField;
        AlertDialog dialog = new AlertDialog.Builder(this).setView(box)
                .setPositiveButton("Simpan", (d, w) -> {
                    String newId = idField.getText().toString().trim();
                    if (newId.matches("[a-zA-Z][a-zA-Z0-9_]*") && (newId.equals(c.id) || !exists(newId))) c.id = newId;
                    else Ui.show(this, "ID tidak dipakai", "ID harus unik, diawali huruf, tanpa spasi");
                    if (textF != null) c.text = textF.getText().toString();
                    if (sizeF != null) try { c.textSize = Integer.parseInt(sizeF.getText().toString().trim()); } catch (Exception ignored) { }
                    if (wF != null) try { c.w = Math.max(8, Integer.parseInt(wF.getText().toString().trim())); } catch (Exception ignored) { }
                    if (hF != null) try { c.h = Math.max(8, Integer.parseInt(hF.getText().toString().trim())); } catch (Exception ignored) { }
                    rebuild();
                })
                .setNeutralButton("Hapus komponen", (d, w) -> { doc.comps.remove(c); rebuild(); })
                .setNegativeButton("Batal", null).create();
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        Theme.fadeIn(box);
    }

    private EditText field(LinearLayout box, String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setSingleLine();
        e.setTextColor(Theme.TEXT);
        e.setHintTextColor(Theme.TEXT_DIM);
        box.addView(e);
        return e;
    }

    private void save() {
        Ui.work(this, "Menyimpan...", () -> { LayoutXml.save(file, doc); return ""; }, r -> Toast.makeText(this, "Layout tersimpan", Toast.LENGTH_SHORT).show());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        Ui.work(this, "Menyimpan...", () -> { LayoutXml.save(file, doc); return ""; }, r -> finish());
    }
}
