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
        title.setTextSize(18);
        title.setPadding(24, 24, 24, 24);
        list.addView(title);
        if (current == null) {
            title.setText("Project APK");
            Ui.button(this, list, "+ Buat APK baru", this::create);
            File[] all = root().listFiles(File::isDirectory);
            if (all == null) return;
            Arrays.sort(all);
            for (File p : all) Ui.button(this, list, p.getName(), () -> { current = p; render(); });
        } else {
            title.setText(current.getName() + "\nKetuk file untuk edit");
            List<File> files = new ArrayList<>();
            collect(current, files);
            Collections.sort(files);
            for (File f : files)
                Ui.button(this, list, f.getPath().substring(current.getPath().length() + 1),
                        () -> startActivity(new Intent(this, EditorActivity.class).putExtra("path", f.getPath())));
            Ui.button(this, list, "+ Tambah file", this::addFile);
            Ui.button(this, list, "▶ BUILD APK", this::build);
            Ui.button(this, list, "⬅ Daftar project", () -> { current = null; render(); });
        }
    }

    private static void collect(File dir, List<File> out) {
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File f : children) {
            if (f.isDirectory()) collect(f, out);
            else if (!f.getName().endsWith(".apk") && !f.getName().endsWith(".idsig")) out.add(f);
        }
    }

    private void create() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText name = new EditText(this);
        name.setSingleLine();
        name.setHint("Nama APK, contoh: Aplikasiku");
        EditText pkg = new EditText(this);
        pkg.setSingleLine();
        pkg.setHint("Package, contoh: com.nama.aplikasi");
        box.addView(name);
        box.addView(pkg);
        new AlertDialog.Builder(this).setTitle("APK baru").setView(box)
                .setPositiveButton("Buat", (d, w) -> {
                    String n = name.getText().toString().trim();
                    String p = pkg.getText().toString().trim();
                    if (!n.matches("[A-Za-z0-9 _-]{1,40}")) Ui.show(this, "Nama salah", "Pakai huruf, angka, spasi, - atau _");
                    else if (!p.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")) Ui.show(this, "Package salah", "Contoh yang benar: com.nama.aplikasi");
                    else if (Arrays.stream(p.split("\\.")).anyMatch(RESERVED::contains))
                        Ui.show(this, "Package salah", "Jangan pakai kata khusus Java seperti new, int, class");
                    else template(n, p);
                })
                .setNegativeButton("Batal", null).show();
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
            put(dir, "res/layout/main.xml", "<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
                    + "    android:layout_width=\"match_parent\"\n    android:layout_height=\"match_parent\"\n"
                    + "    android:gravity=\"center\"\n    android:orientation=\"vertical\">\n\n"
                    + "    <TextView\n        android:id=\"@+id/teks\"\n        android:layout_width=\"wrap_content\"\n"
                    + "        android:layout_height=\"wrap_content\"\n        android:text=\"Halo!\"\n"
                    + "        android:textSize=\"24sp\" />\n</LinearLayout>\n");
            put(dir, "java/" + pkg.replace('.', '/') + "/MainActivity.java", "package " + pkg + ";\n\n"
                    + "import android.app.Activity;\nimport android.os.Bundle;\n\n"
                    + "public class MainActivity extends Activity {\n    @Override\n"
                    + "    protected void onCreate(Bundle b) {\n        super.onCreate(b);\n"
                    + "        setContentView(R.layout.main);\n    }\n}\n");
            current = dir;
            render();
        } catch (IOException e) {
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
