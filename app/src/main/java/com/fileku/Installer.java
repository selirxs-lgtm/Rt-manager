package com.fileku;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Instal APK dan paket split (.apks, .apkm, .xapk). */
final class Installer {
    static final String ACTION = "com.fileku.INSTALL_STATUS";

    static void install(final Activity a, final File file) {
        Ui.work(a, "Memasang " + file.getName() + "...", () -> {
            boolean single = file.getName().toLowerCase(Locale.ROOT).endsWith(".apk");
            if (single && Fs.shizuku) {
                // Shizuku: pasang langsung tanpa konfirmasi
                if (file.canRead()) {
                    try (InputStream in = new FileInputStream(file)) {
                        return new String(Fs.run("pm install -r -S " + file.length(), in), "UTF-8");
                    }
                }
                return Fs.sh("cat " + Fs.q(file.getPath()) + " | pm install -r -S $(stat -c %s " + Fs.q(file.getPath()) + ")");
            }
            File local = file;
            boolean temp = false;
            if (!file.canRead()) {
                local = new File(a.getCacheDir(), single ? "pasang.apk" : "pasang.apks");
                try (OutputStream out = new FileOutputStream(local)) {
                    out.write(Fs.run("cat " + Fs.q(file.getPath()), null));
                }
                temp = true;
            }
            try {
                session(a, local, single);
            } finally {
                if (temp) local.delete();
            }
            return "";
        }, r -> {
            if (!r.isEmpty()) Ui.show(a, "Hasil instal", r);
        });
    }

    private static void session(Activity a, File file, boolean single) throws Exception {
        PackageInstaller pi = a.getPackageManager().getPackageInstaller();
        int id = pi.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
        try (PackageInstaller.Session s = pi.openSession(id)) {
            int count = 0;
            if (single) {
                try (InputStream in = new FileInputStream(file); OutputStream out = s.openWrite("base.apk", 0, file.length())) {
                    Fs.copy(in, out);
                    s.fsync(out);
                    count++;
                }
            } else {
                try (ZipFile zip = new ZipFile(file)) {
                    for (ZipEntry e : Collections.list(zip.entries())) {
                        if (!e.getName().endsWith(".apk")) continue;
                        try (InputStream in = zip.getInputStream(e); OutputStream out = s.openWrite("part" + count + ".apk", 0, e.getSize())) {
                            Fs.copy(in, out);
                            s.fsync(out);
                        }
                        count++;
                    }
                }
            }
            if (count == 0) throw new IOException("Tidak ada file APK di dalam paket ini");
            Intent i = new Intent(a, MainActivity.class).setAction(ACTION);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            s.commit(PendingIntent.getActivity(a, id, i, flags).getIntentSender());
        } catch (Exception e) {
            try { pi.abandonSession(id); } catch (Exception ignored) { }
            throw e;
        }
    }

    @SuppressWarnings("deprecation")
    static void status(Activity a, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            a.startActivity((Intent) i.getParcelableExtra(Intent.EXTRA_INTENT));
        } else if (status == PackageInstaller.STATUS_SUCCESS) {
            Ui.show(a, "Instal", "Berhasil dipasang");
        } else {
            Ui.show(a, "Instal gagal", String.valueOf(i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)));
        }
    }
}
