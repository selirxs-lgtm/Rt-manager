package com.fileku;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.webkit.*;
import android.widget.*;
import java.io.File;
import java.util.Locale;

public class EditorActivity extends Activity {
    private String path;
    private EditText editor;
    private boolean dirty;
    private boolean loaded;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        path = getIntent().getStringExtra("path");
        LinearLayout root = Ui.column(this);
        LinearLayout bar = Ui.bar(this, root);
        TextView title = new TextView(this);
        title.setText(new File(path).getName());
        title.setTextColor(Theme.TEXT);
        title.setTextSize(15);
        title.setTypeface(title.getTypeface(), Typeface.BOLD);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(Theme.dp(this, 4), 0, Theme.dp(this, 16), 0);
        bar.addView(title);
        Ui.accentButton(this, bar, "Simpan", () -> save(null));
        Ui.button(this, bar, "Tes error", this::test);
        Ui.button(this, bar, "Cari & ganti", this::replace);
        Ui.button(this, bar, "Ke baris", () -> Ui.ask(this, "Nomor baris", "", this::jump));
        Theme.staggerChildren(bar);
        editor = new EditText(this);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setTextSize(13);
        editor.setTextColor(Theme.TEXT);
        editor.setBackgroundColor(Theme.BG);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setSaveEnabled(false);
        editor.setEnabled(false);
        root.addView(editor, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        editor.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            public void onTextChanged(CharSequence s, int a, int c, int d) { dirty = true; }
            public void afterTextChanged(Editable s) { }
        });
        Ui.work(this, "Membuka...", () -> {
            byte[] data = Fs.read(path);
            for (byte x : data) if (x == 0) throw new Exception("Ini file biner, bukan teks");
            return new String(data, "UTF-8");
        }, text -> {
            editor.setText(text);
            editor.setEnabled(true);
            dirty = false;
            loaded = true;
        });
    }

    private void save(Runnable after) {
        if (!loaded) return;
        final String text = editor.getText().toString();
        Ui.work(this, "Menyimpan...", () -> { Fs.write(path, text); return ""; }, r -> {
            dirty = false;
            Toast.makeText(this, "Tersimpan", Toast.LENGTH_SHORT).show();
            if (after != null) after.run();
        });
    }

    private void test() {
        if (!loaded) return;
        final String text = editor.getText().toString();
        String low = path.toLowerCase(Locale.ROOT);
        if (low.endsWith(".json")) Ui.work(this, "Mengecek...", () -> Checker.json(text), r -> Ui.show(this, "Hasil tes", r));
        else if (low.endsWith(".lua")) Ui.work(this, "Menjalankan...", () -> Checker.lua(text), r -> Ui.show(this, "Hasil tes", r));
        else if (low.endsWith(".xml")) Ui.show(this, "Hasil tes", Checker.xml(text));
        else if (low.endsWith(".html") || low.endsWith(".htm")) preview(text);
        else Ui.show(this, "Tes error", "Tes cuma untuk .json, .html, .lua, dan .xml");
    }

    private void preview(String text) {
        final TextView log = new TextView(this);
        log.setText(Checker.html(text) + "\n");
        log.setTextIsSelectable(true);
        log.setTextColor(Theme.TEXT_DIM);
        int pad = Theme.dp(this, 14);
        log.setPadding(pad, pad, pad, pad);
        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                log.append(m.messageLevel() + " baris " + m.lineNumber() + ": " + m.message() + "\n");
                return true;
            }
        });
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Theme.card(this));
        box.setClipToOutline(true);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Theme.SURFACE_ALT);
        scroll.addView(log);
        box.addView(web, new LinearLayout.LayoutParams(-1, 700));
        box.addView(scroll, new LinearLayout.LayoutParams(-1, 300));
        AlertDialog d = new AlertDialog.Builder(this).setView(box).setPositiveButton("Tutup", null)
                .setOnDismissListener(dd -> web.destroy()).create();
        d.show();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        Theme.fadeIn(box);
        web.loadDataWithBaseURL(null, text, "text/html", "UTF-8", null);
    }

    private void replace() {
        Ui.ask(this, "Cari teks", "", find -> {
            if (find.isEmpty()) return;
            int from = editor.getSelectionEnd();
            String text = editor.getText().toString();
            int at = text.indexOf(find, Math.max(from, 0));
            if (at < 0) at = text.indexOf(find);
            if (at < 0) { Toast.makeText(this, "Tidak ketemu", Toast.LENGTH_SHORT).show(); return; }
            editor.requestFocus();
            editor.setSelection(at, at + find.length());
            Ui.ask(this, "Ganti semua dengan (Batal = hanya cari)", find, with -> editor.setText(text.replace(find, with)));
        });
    }

    private void jump(String value) {
        try {
            int want = Integer.parseInt(value), at = 0;
            String text = editor.getText().toString();
            for (int i = 1; i < want; i++) {
                int next = text.indexOf('\n', at);
                if (next < 0) break;
                at = next + 1;
            }
            editor.requestFocus();
            editor.setSelection(at);
        } catch (NumberFormatException ignored) {
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (!dirty) { super.onBackPressed(); return; }
        new AlertDialog.Builder(this).setMessage("Simpan perubahan?")
                .setPositiveButton("Simpan", (d, w) -> save(this::finish))
                .setNegativeButton("Buang", (d, w) -> finish())
                .setNeutralButton("Batal", null).show();
    }
}
