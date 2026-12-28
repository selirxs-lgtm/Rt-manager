package com.fileku;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.*;

/** Komponen UI kecil dan pekerjaan di background. */
final class Ui {
    interface Job { String run() throws Exception; }
    interface Done { void done(String result); }
    interface Text { void ok(String value); }

    static LinearLayout column(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setFitsSystemWindows(true);
        l.setBackgroundColor(Theme.BG);
        return l;
    }

    /** Baris tombol atas, dengan latar gradien dan sedikit bayangan. */
    static LinearLayout bar(Activity a, LinearLayout parent) {
        int pad = Theme.dp(a, 10);
        HorizontalScrollView scroll = new HorizontalScrollView(a);
        scroll.setBackground(Theme.bar(a));
        scroll.setPadding(pad, pad, pad, pad);
        scroll.setElevation(Theme.dp(a, 4));
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(row);
        parent.addView(scroll);
        return row;
    }

    static Button button(Activity a, LinearLayout parent, String label, final Runnable action) {
        return button(a, parent, label, action, false);
    }

    static Button accentButton(Activity a, LinearLayout parent, String label, final Runnable action) {
        return button(a, parent, label, action, true);
    }

    private static Button button(Activity a, LinearLayout parent, String label, final Runnable action, boolean accent) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(accent ? Theme.BG : Theme.TEXT);
        b.setTypeface(b.getTypeface(), accent ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        b.setBackground(Theme.pill(a, accent ? Theme.ACCENT : Theme.SURFACE_ALT, accent ? 0x30000000 : 0x40FFFFFF));
        int padH = Theme.dp(a, 16), padV = Theme.dp(a, 10), margin = Theme.dp(a, 4);
        b.setPadding(padH, padV, padH, padV);
        b.setMinWidth(0);
        b.setMinHeight(0);
        b.setStateListAnimator(null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(margin, margin, margin, margin);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> action.run());
        Theme.pressFeedback(b);
        parent.addView(b);
        return b;
    }

    /** Lebarkan tombol supaya penuh, dipakai di daftar menu vertikal. */
    static void fullWidth(Button b) {
        ViewGroup.LayoutParams p = b.getLayoutParams();
        if (p instanceof LinearLayout.LayoutParams) {
            ((LinearLayout.LayoutParams) p).width = -1;
            b.setLayoutParams(p);
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        }
    }

    private static void styleDialog(AlertDialog d) {
        Window w = d.getWindow();
        if (w == null) return;
        w.setBackgroundDrawableResource(android.R.color.transparent);
    }

    private static TextView themedTitle(Activity a, String title) {
        TextView t = new TextView(a);
        t.setText(title);
        t.setTextColor(Theme.TEXT);
        t.setTextSize(17);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        int pad = Theme.dp(a, 20);
        t.setPadding(pad, pad, pad, Theme.dp(a, 8));
        return t;
    }

    private static LinearLayout card(Activity a) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Theme.card(a));
        return box;
    }

    static void show(Activity a, String title, String message) {
        if (a.isFinishing()) return;
        LinearLayout box = card(a);
        box.addView(themedTitle(a, title));
        TextView t = new TextView(a);
        t.setText(message);
        t.setTextColor(Theme.TEXT_DIM);
        t.setTextIsSelectable(true);
        int pad = Theme.dp(a, 20);
        t.setPadding(pad, 0, pad, pad);
        ScrollView s = new ScrollView(a);
        s.addView(t);
        box.addView(s);
        AlertDialog d = new AlertDialog.Builder(a).setView(box).setPositiveButton("OK", null).create();
        d.show();
        styleDialog(d);
        Theme.fadeIn(box);
    }

    static void ask(Activity a, String title, String preset, final Text ok) {
        LinearLayout box = card(a);
        box.addView(themedTitle(a, title));
        final EditText e = new EditText(a);
        e.setSingleLine();
        e.setText(preset);
        e.setTextColor(Theme.TEXT);
        e.setHintTextColor(Theme.TEXT_DIM);
        e.setBackground(null);
        int pad = Theme.dp(a, 20);
        e.setPadding(pad, Theme.dp(a, 4), pad, pad);
        box.addView(e);
        AlertDialog d = new AlertDialog.Builder(a).setView(box)
                .setPositiveButton("OK", (dd, w) -> ok.ok(e.getText().toString().trim()))
                .setNegativeButton("Batal", null).create();
        d.show();
        styleDialog(d);
        Theme.fadeIn(box);
    }

    static void confirm(Activity a, String message, final Runnable yes) {
        LinearLayout box = card(a);
        TextView t = new TextView(a);
        t.setText(message);
        t.setTextColor(Theme.TEXT);
        int pad = Theme.dp(a, 20);
        t.setPadding(pad, pad, pad, Theme.dp(a, 8));
        box.addView(t);
        AlertDialog d = new AlertDialog.Builder(a).setView(box)
                .setPositiveButton("Ya", (dd, w) -> yes.run())
                .setNegativeButton("Batal", null).create();
        d.show();
        styleDialog(d);
        Theme.fadeIn(box);
    }

    private static final String[] SWATCHES = {"#FFFFFF", "#000000", "#F5F6FA", "#1B1F27",
            "#6C5CE7", "#00D9C0", "#2D6CDF", "#27AE60", "#E67E22", "#FF6B6B", "#9B59B6", "#FFB86C"};

    /** Dialog pilih warna: kotak warna siap pakai, atau ketik kode hex sendiri. */
    static void pickColor(Activity a, String preset, final Text onPick) {
        LinearLayout box = card(a);
        box.addView(themedTitle(a, "Pilih warna"));
        GridLayout grid = new GridLayout(a);
        grid.setColumnCount(6);
        int gpad = Theme.dp(a, 20);
        grid.setPadding(gpad, 0, gpad, Theme.dp(a, 6));
        final EditText hex = new EditText(a);
        for (final String c : SWATCHES) {
            View sw = new View(a);
            int size = Theme.dp(a, 32), m = Theme.dp(a, 4);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = size; lp.height = size; lp.setMargins(m, m, m, m);
            sw.setLayoutParams(lp);
            android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
            d.setColor(Color.parseColor(c));
            d.setCornerRadius(Theme.dp(a, 8));
            d.setStroke(Theme.dp(a, 1), 0x40FFFFFF);
            sw.setBackground(d);
            sw.setOnClickListener(v -> hex.setText(c));
            grid.addView(sw);
        }
        box.addView(grid);
        hex.setSingleLine();
        hex.setText(preset == null ? "#FFFFFF" : preset);
        hex.setTextColor(Theme.TEXT);
        hex.setHintTextColor(Theme.TEXT_DIM);
        hex.setHint("#RRGGBB");
        int pad = Theme.dp(a, 20);
        hex.setPadding(pad, Theme.dp(a, 4), pad, pad);
        box.addView(hex);
        AlertDialog d = new AlertDialog.Builder(a).setView(box)
                .setPositiveButton("Pakai", (dd, w) -> {
                    String v = hex.getText().toString().trim();
                    try {
                        Color.parseColor(v);
                        onPick.ok(v);
                    } catch (Exception e) {
                        show(a, "Warna salah", "Pakai format #RRGGBB, contoh #FF8800");
                    }
                })
                .setNegativeButton("Batal", null).create();
        d.show();
        styleDialog(d);
        Theme.fadeIn(box);
    }

    static void menu(Activity a, String title, String[] items, DialogInterface.OnClickListener click) {
        AlertDialog d = new AlertDialog.Builder(a).setTitle(title).setItems(items, click).create();
        d.show();
    }

    static void work(final Activity a, String label, final Job job, final Done done) {
        LinearLayout box = card(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        ProgressBar spinner = new ProgressBar(a);
        spinner.getIndeterminateDrawable().setTint(Theme.ACCENT);
        int pad = Theme.dp(a, 18);
        box.setPadding(pad, pad, pad, pad);
        box.addView(spinner);
        TextView t = new TextView(a);
        t.setText(label);
        t.setTextColor(Theme.TEXT);
        t.setPadding(Theme.dp(a, 16), 0, 0, 0);
        box.addView(t);
        final AlertDialog wait = new AlertDialog.Builder(a).setView(box).setCancelable(false).create();
        wait.show();
        styleDialog(wait);
        Theme.fadeIn(box);
        new Thread(null, () -> {
            String result = null;
            Throwable error = null;
            try {
                result = job.run();
            } catch (Throwable t2) {
                error = t2;
            }
            final String r = result;
            final Throwable e = error;
            a.runOnUiThread(() -> {
                if (a.isDestroyed()) return;
                wait.dismiss();
                if (e == null) done.done(r);
                else show(a, "Error", e.getMessage() == null ? e.toString() : e.getMessage());
            });
        }, "kerja", 8 * 1024 * 1024).start();
    }
}
