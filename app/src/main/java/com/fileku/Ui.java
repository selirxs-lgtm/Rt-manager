package com.fileku;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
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
        return l;
    }

    static LinearLayout bar(Activity a, LinearLayout parent) {
        HorizontalScrollView scroll = new HorizontalScrollView(a);
        LinearLayout row = new LinearLayout(a);
        scroll.addView(row);
        parent.addView(scroll);
        return row;
    }

    static Button button(Activity a, LinearLayout parent, String label, final Runnable action) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(v -> action.run());
        parent.addView(b);
        return b;
    }

    static void show(Activity a, String title, String message) {
        if (a.isFinishing()) return;
        TextView t = new TextView(a);
        t.setText(message);
        t.setTextIsSelectable(true);
        t.setPadding(40, 20, 40, 20);
        ScrollView s = new ScrollView(a);
        s.addView(t);
        new AlertDialog.Builder(a).setTitle(title).setView(s).setPositiveButton("OK", null).show();
    }

    static void ask(Activity a, String title, String preset, final Text ok) {
        final EditText e = new EditText(a);
        e.setSingleLine();
        e.setText(preset);
        new AlertDialog.Builder(a).setTitle(title).setView(e)
                .setPositiveButton("OK", (d, w) -> ok.ok(e.getText().toString().trim()))
                .setNegativeButton("Batal", null).show();
    }

    static void confirm(Activity a, String message, final Runnable yes) {
        new AlertDialog.Builder(a).setMessage(message)
                .setPositiveButton("Ya", (d, w) -> yes.run())
                .setNegativeButton("Batal", null).show();
    }

    static void menu(Activity a, String title, String[] items, DialogInterface.OnClickListener click) {
        new AlertDialog.Builder(a).setTitle(title).setItems(items, click).show();
    }

    static void work(final Activity a, String label, final Job job, final Done done) {
        final AlertDialog wait = new AlertDialog.Builder(a).setMessage(label).setCancelable(false).show();
        new Thread(null, () -> {
            String result = null;
            Throwable error = null;
            try {
                result = job.run();
            } catch (Throwable t) {
                error = t;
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
