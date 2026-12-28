package com.fileku;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.widget.*;
import java.io.*;
import java.util.*;

/** Menu buat APK: daftar project, edit XML dan Java, build. */
public class ProjectActivity extends Activity {
    private static final List<String> RESERVED = Arrays.asList(("abstract assert boolean break byte case catch char class const "
            + "continue default do double else enum extends false final finally float for goto if implements import instanceof "
            + "int interface long native new null package private protected public return short static strictfp super switch "
            + "synchronized this throw throws transient true try void volatile while").split(" "));
    private LinearLayout list;
    private File current;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null && b.getString("current") != null) current = new File(b.getString("current"));
        LinearLayout root = Ui.column(this);
        ScrollView scroll = new ScrollView(this);
        list = Ui.column(this);
        list.setFitsSystemWindows(false);
        scroll.addView(list);
        root.addView(scroll);
        setContentView(root);
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        if (current != null) b.putString("current", current.getPath());
    }

    private File root() {
        return new File(Environment.getExternalStorageDirectory(), "FileKu/projects");
    }

    private void render() {
        list.removeAllViews();
        TextView title = new TextView(this);
        title.setTextSize(19);
        title.setTextColor(Theme.TEXT);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        int pad = Theme.dp(this, 22);
        title.setPadding(pad, pad, pad, Theme.dp(this, 6));
        list.addView(title);
        if (current == null) {
            title.setText("Project APK");
            Ui.fullWidth(Ui.accentButton(this, list, "+ Buat APK baru", this::create));
            File[] all = root().listFiles(File::isDirectory);
            if (all != null) {
                Arrays.sort(all);
                for (File p : all) Ui.fullWidth(Ui.button(this, list, "\uD83D\uDCC1 " + p.getName(), () -> { current = p; render(); }));
            }
        } else {
            title.setText(current.getName());
            TextView hint = new TextView(this);
            hint.setText("Ketuk file untuk edit");
            hint.setTextColor(Theme.TEXT_DIM);
            hint.setTextSize(13);
            hint.setPadding(pad, 0, pad, Theme.dp(this, 10));
            list.addView(hint);
            List<File> files = new ArrayList<>();
            collect(current, files);
            Collections.sort(files);
            for (File f : files)
                Ui.fullWidth(Ui.button(this, list, "\uD83D\uDCC4 " + f.getPath().substring(current.getPath().length() + 1),
                        () -> openFile(f)));
            Ui.fullWidth(Ui.button(this, list, "+ Tambah file", this::addFile));
            Ui.fullWidth(Ui.accentButton(this, list, "▶ BUILD APK", this::build));
            Ui.fullWidth(Ui.button(this, list, "⬅ Daftar project", () -> { current = null; render(); }));
        }
        Theme.staggerChildren(list);
    }

    private void openFile(File f) {
        String rel = f.getPath().substring(current.getPath().length() + 1);
        if (rel.equals("res/layout/main.xml")) {
            Ui.menu(this, "Buka dengan", new String[]{"Mode Desain (susun seret)", "Mode Ketik (teks XML)"}, (d, w) -> {
                if (w == 0) startActivity(new Intent(this, DesignerActivity.class).putExtra("path", f.getPath()));
                else startActivity(new Intent(this, EditorActivity.class).putExtra("path", f.getPath()));
            });
        } else if (f.getName().equals("MainActivity.java")) {
            Ui.menu(this, "Buka dengan", new String[]{"Mode Blok (susun blok)", "Mode Ketik (teks Java)"}, (d, w) -> {
                if (w == 0) startActivity(new Intent(this, BlockActivity.class)
                        .putExtra("project", current.getPath()).putExtra("mainJava", f.getPath()));
                else startActivity(new Intent(this, EditorActivity.class).putExtra("path", f.getPath()));
            });
        } else {
            startActivity(new Intent(this, EditorActivity.class).putExtra("path", f.getPath()));
        }
    }

    private static void collect(File dir, List<File> out) {
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File f : children) {
            if (f.isDirectory()) collect(f, out);
            else if (!f.getName().endsWith(".apk") && !f.getName().endsWith(".idsig") && !f.getName().equals("blocks.json")) out.add(f);
        }
    }

    private void create() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Theme.card(this));
        int pad = Theme.dp(this, 20);
        box.setPadding(pad, pad, pad, Theme.dp(this, 6));
        TextView title = new TextView(this);
        title.setText("APK baru");
        title.setTextColor(Theme.TEXT);
        title.setTextSize(17);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setPadding(0, 0, 0, Theme.dp(this, 10));
        box.addView(title);
        EditText name = new EditText(this);
        name.setSingleLine();
        name.setHint("Nama APK, contoh: Aplikasiku");
        name.setTextColor(Theme.TEXT);
        name.setHintTextColor(Theme.TEXT_DIM);
        EditText pkg = new EditText(this);
        pkg.setSingleLine();
        pkg.setHint("Package, contoh: com.nama.aplikasi");
        pkg.setTextColor(Theme.TEXT);
        pkg.setHintTextColor(Theme.TEXT_DIM);
        box.addView(name);
        box.addView(pkg);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(box)
                .setPositiveButton("Buat", (d, w) -> {
                    String n = name.getText().toString().trim();
                    String p = pkg.getText().toString().trim();
                    if (!n.matches("[A-Za-z0-9 _-]{1,40}")) Ui.show(this, "Nama salah", "Pakai huruf, angka, spasi, - atau _");
                    else if (!p.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")) Ui.show(this, "Package salah", "Contoh yang benar: com.nama.aplikasi");
                    else if (Arrays.stream(p.split("\\.")).anyMatch(RESERVED::contains))
                        Ui.show(this, "Package salah", "Jangan pakai kata khusus Java seperti new, int, class");
                    else template(n, p);
                })
                .setNegativeButton("Batal", null).create();
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        Theme.fadeIn(box);
    }

    private void template(String name, String pkg) {
        File dir = new File(root(), name);
        if (dir.exists()) { Ui.show(this, "Sudah ada", "Project dengan nama itu sudah ada"); return; }
        try {
            put(dir, "AndroidManifest.xml", "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                    + "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
                    + "    package=\"" + pkg + "\">\n\n"
                    + "    <application\n        android:label=\"@string/app_name\"\n"
                    + "        android:theme=\"@android:style/Theme.Material.Light\">\n"
                    + "        <activity android:name=\".MainActivity\" android:exported=\"true\">\n"
                    + "            <intent-filter>\n"
                    + "                <action android:name=\"android.intent.action.MAIN\" />\n"
                    + "                <category android:name=\"android.intent.category.LAUNCHER\" />\n"
                    + "            </intent-filter>\n        </activity>\n    </application>\n</manifest>\n");
            put(dir, "res/values/strings.xml", "<resources>\n    <string name=\"app_name\">" + name + "</string>\n</resources>\n");

            File layoutFile = new File(dir, "res/layout/main.xml");
            layoutFile.getParentFile().mkdirs();
            LayoutXml.Doc ld = new LayoutXml.Doc();
            ld.background = "#121212";
            Comp teks = new Comp("TextView", "teks", 120, 260);
            teks.text = "Halo!";
            teks.textSize = 24;
            teks.textColor = "#FFFFFF";
            ld.comps.add(teks);
            LayoutXml.save(layoutFile, ld);

            put(dir, "java/" + pkg.replace('.', '/') + "/MainActivity.java", "package " + pkg + ";\n\n"
                    + "import android.app.Activity;\nimport android.os.Bundle;\nimport android.view.View;\nimport android.widget.*;\n\n"
                    + "public class MainActivity extends Activity {\n"
                    + "    // BLOCK:VARS:BEGIN\n    // BLOCK:VARS:END\n\n"
                    + "    @Override\n    protected void onCreate(Bundle b) {\n        super.onCreate(b);\n"
                    + "        setContentView(R.layout.main);\n"
                    + "        // BLOCK:onCreate:BEGIN\n        // BLOCK:onCreate:END\n    }\n"
                    + "    // BLOCK:METHODS:BEGIN\n    // BLOCK:METHODS:END\n}\n");

            BlocksDoc bd = new BlocksDoc();
            bd.events.put("onCreate", new ArrayList<>());
            bd.save(dir);

            current = dir;
            render();
        } catch (Exception e) {
            Ui.show(this, "Gagal", e.getMessage() + "\nPastikan izin akses semua file sudah aktif.");
        }
    }

    private static void put(File dir, String path, String text) throws IOException {
        File f = new File(dir, path);
        f.getParentFile().mkdirs();
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8")) { w.write(text); }
    }

    private void addFile() {
        Ui.ask(this, "Path file, contoh: res/values/colors.xml", "", path -> {
            if (path.isEmpty() || path.startsWith("/") || path.contains("..")) return;
            File f = new File(current, path);
            if (f.exists()) return;
            try {
                put(current, path, "");
                render();
            } catch (IOException e) {
                Ui.show(this, "Gagal", e.getMessage());
            }
        });
    }

    private void build() {
        final File project = current;
        Ui.work(this, "Build APK, tunggu...", () -> Builder.build(this, project, project.getName()),
                apk -> Ui.confirm(this, "Berhasil:\n" + apk + "\n\nPasang sekarang?",
                        () -> Installer.install(this, new File(apk))));
    }
}
