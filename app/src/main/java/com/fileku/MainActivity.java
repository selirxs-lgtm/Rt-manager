package com.fileku;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private String dir;
    private String clip;
    private boolean clipMove;
    private String filter = "";
    private final List<String> names = new ArrayList<>();
    private final List<String> shown = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private TextView pathView;
    private Button shizukuButton;

    private final Shizuku.OnRequestPermissionResultListener permission = (code, result) -> {
        if (result == PackageManager.PERMISSION_GRANTED) setShizuku(true);
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dir = b != null ? b.getString("dir") : Environment.getExternalStorageDirectory().getPath();

        LinearLayout root = Ui.column(this);
        LinearLayout bar = Ui.bar(this, root);
        Ui.button(this, bar, "⬆ Naik", this::up);
        Ui.button(this, bar, "+ Baru", this::create);
        Ui.button(this, bar, "Tempel", this::paste);
        Ui.button(this, bar, "Cari", () -> Ui.ask(this, "Cari nama di folder ini", filter, v -> { filter = v; apply(); }));
        Ui.button(this, bar, "Buat APK", () -> startActivity(new Intent(this, ProjectActivity.class)));
        shizukuButton = Ui.button(this, bar, "Shizuku: mati", this::toggleShizuku);
        pathView = new TextView(this);
        pathView.setPadding(24, 8, 24, 8);
        pathView.setOnClickListener(v -> Ui.ask(this, "Buka folder", dir, this::open));
        root.addView(pathView);
        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, shown);
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> click(shown.get(pos)));
        list.setOnItemLongClickListener((p, v, pos, id) -> { actions(shown.get(pos)); return true; });
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        try { Shizuku.addRequestPermissionResultListener(permission); } catch (Throwable ignored) { }
        askStorage();
        handle(getIntent());
    }

    @Override
    protected void onDestroy() {
        try { Shizuku.removeRequestPermissionResultListener(permission); } catch (Throwable ignored) { }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putString("dir", dir);
    }

    @Override
    protected void onResume() {
        super.onResume();
        shizukuButton.setText(Fs.shizuku ? "Shizuku: aktif" : "Shizuku: mati");
        refresh();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        handle(i);
    }

    private void handle(Intent i) {
        if (Installer.ACTION.equals(i.getAction())) {
            Installer.status(this, i);
        } else if (i.getData() != null) {
            final Uri uri = i.getData();
            i.setData(null);
            Ui.work(this, "Membaca APK...", () -> {
                File f = new File(getExternalCacheDir(), "masuk.apk");
                try (InputStream in = getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(f)) {
                    Fs.copy(in, out);
                }
                return f.getPath();
            }, path -> Ui.confirm(this, "Pasang APK ini?", () -> Installer.install(this, new File(path))));
        }
    }

    private void askStorage() {
        if (Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager())
                Ui.confirm(this, "Izinkan akses semua file?", () -> startActivity(new Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()))));
        } else if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        refresh();
    }

    private void toggleShizuku() {
        if (Fs.shizuku) { setShizuku(false); return; }
        try {
            if (!Shizuku.pingBinder()) Ui.show(this, "Shizuku", "Shizuku belum jalan. Buka aplikasi Shizuku dan start dulu.");
            else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) setShizuku(true);
            else Shizuku.requestPermission(7);
        } catch (Throwable t) {
            Ui.show(this, "Shizuku", String.valueOf(t));
        }
    }

    private void setShizuku(boolean on) {
        Fs.shizuku = on && Fs.shizukuReady();
        shizukuButton.setText(Fs.shizuku ? "Shizuku: aktif" : "Shizuku: mati");
        refresh();
    }

    private String path(String name) {
        return new File(dir, name.endsWith("/") ? name.substring(0, name.length() - 1) : name).getPath();
    }

    private void open(String target) {
        dir = new File(target).getPath();
        filter = "";
        refresh();
    }

    private void up() {
        String parent = new File(dir).getParent();
        if (parent != null) open(parent);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (!dir.equals(Environment.getExternalStorageDirectory().getPath()) && new File(dir).getParent() != null) up();
        else super.onBackPressed();
    }

    private void refresh() {
        final String at = dir;
        pathView.setText(at);
        new Thread(() -> {
            String out;
            String error = null;
            try {
                out = Fs.sh("ls -1Ap " + Fs.q(at + "/"));
            } catch (Exception e) {
                out = "";
                error = e.getMessage();
            }
            final List<String> found = new ArrayList<>();
            for (String s : out.split("\n")) if (!s.isEmpty()) found.add(s);
            Collections.sort(found, (x, y) -> x.endsWith("/") != y.endsWith("/")
                    ? (x.endsWith("/") ? -1 : 1) : x.compareToIgnoreCase(y));
            final String problem = error;
            runOnUiThread(() -> {
                if (!at.equals(dir)) return;
                names.clear();
                names.addAll(found);
                pathView.setText(problem == null ? at : at + "\n" + problem);
                apply();
            });
        }).start();
    }

    private void apply() {
        shown.clear();
        for (String n : names)
            if (n.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT))) shown.add(n);
        adapter.notifyDataSetChanged();
    }

    private void click(String name) {
        String p = path(name);
        String low = name.toLowerCase(Locale.ROOT);
        if (name.endsWith("/")) open(p);
        else if (low.endsWith(".apk") || low.endsWith(".apks") || low.endsWith(".apkm") || low.endsWith(".xapk"))
            Ui.confirm(this, "Pasang " + name + "?", () -> Installer.install(this, new File(p)));
        else if (low.endsWith(".zip")) actions(name);
        else edit(p);
    }

    private void edit(String p) {
        startActivity(new Intent(this, EditorActivity.class).putExtra("path", p));
    }

    private void shell(String command) {
        Ui.work(this, "Proses...", () -> Fs.sh(command), r -> refresh());
    }

    private static boolean badName(String n) {
        return n.isEmpty() || n.contains("/") || n.equals(".") || n.equals("..");
    }

    private void create() {
        Ui.menu(this, "Buat baru", new String[]{"File", "Folder"}, (d, which) ->
                Ui.ask(this, "Nama", "", n -> {
                    if (badName(n)) return;
                    String p = Fs.q(path(n));
                    shell("[ ! -e " + p + " ] || { echo 'Nama sudah dipakai'; exit 1; }; " + (which == 0 ? "touch " : "mkdir ") + p);
                }));
    }

    private void paste() {
        if (clip == null) { Toast.makeText(this, "Belum ada yang disalin", Toast.LENGTH_SHORT).show(); return; }
        String target = path(new File(clip).getName());
        if (new File(target).equals(new File(clip)) || target.startsWith(clip + "/")) {
            Ui.show(this, "Tempel", "Pilih folder tujuan yang lain");
            return;
        }
        String check = "[ ! -e " + Fs.q(target) + " ] || { echo 'Sudah ada file dengan nama itu'; exit 1; }; ";
        shell(check + (clipMove ? "mv " : "cp -r ") + Fs.q(clip) + " " + Fs.q(target));
        if (clipMove) clip = null;
    }

    private void actions(String name) {
        String p = path(name);
        String[] items = {"Buka di editor", "Salin", "Potong", "Ganti nama", "Hapus", "Jadikan ZIP", "Ekstrak ZIP", "Info", "Pasang sebagai APK"};
        Ui.menu(this, name, items, (d, which) -> {
            switch (which) {
                case 0: if (!name.endsWith("/")) edit(p); break;
                case 1: clip = p; clipMove = false; break;
                case 2: clip = p; clipMove = true; break;
                case 3:
                    Ui.ask(this, "Nama baru", new File(p).getName(), n -> {
                        if (badName(n)) return;
                        String t = Fs.q(path(n));
                        shell("[ ! -e " + t + " ] || { echo 'Nama sudah dipakai'; exit 1; }; mv " + Fs.q(p) + " " + t);
                    });
                    break;
                case 4: Ui.confirm(this, "Hapus " + name + "? Tidak bisa dibatalkan.", () -> shell("rm -rf " + Fs.q(p))); break;
                case 5: Ui.work(this, "Membuat ZIP...", () -> { zip(new File(p)); return ""; }, r -> refresh()); break;
                case 6: Ui.work(this, "Mengekstrak...", () -> { unzip(new File(p)); return ""; }, r -> refresh()); break;
                case 7: Ui.work(this, "Membaca...", () -> Fs.sh("ls -ld " + Fs.q(p) + "; du -sh " + Fs.q(p)), r -> Ui.show(this, "Info", r)); break;
                case 8: if (!name.endsWith("/")) Installer.install(this, new File(p)); break;
            }
        });
    }

    private static void zip(File src) throws IOException {
        File out = new File(src.getPath() + ".zip");
        if (out.exists()) throw new IOException(out.getName() + " sudah ada");
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(out))) {
            add(z, src, src.getName());
        }
    }

    private static void add(ZipOutputStream z, File f, String name) throws IOException {
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children == null) throw new IOException("Tidak bisa membaca " + f);
            z.putNextEntry(new ZipEntry(name + "/"));
            z.closeEntry();
            for (File c : children) add(z, c, name + "/" + c.getName());
        } else {
            z.putNextEntry(new ZipEntry(name));
            try (InputStream in = new FileInputStream(f)) { Fs.copy(in, z); }
            z.closeEntry();
        }
    }

    private static void unzip(File src) throws IOException {
        File out = new File(src.getParentFile(), src.getName().replaceFirst("\\.[^.]+$", "") + "_ekstrak");
        String base = out.getCanonicalPath() + File.separator;
        try (ZipFile z = new ZipFile(src)) {
            for (ZipEntry e : Collections.list(z.entries())) {
                File f = new File(out, e.getName());
                if (!f.getCanonicalPath().startsWith(base)) throw new IOException("ZIP berbahaya: " + e.getName());
                if (e.isDirectory()) { f.mkdirs(); continue; }
                f.getParentFile().mkdirs();
                try (InputStream in = z.getInputStream(e); OutputStream o = new FileOutputStream(f)) { Fs.copy(in, o); }
            }
        }
    }
}
