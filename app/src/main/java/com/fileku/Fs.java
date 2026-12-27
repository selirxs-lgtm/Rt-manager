package com.fileku;

import android.content.pm.PackageManager;
import java.io.*;
import rikka.shizuku.Shizuku;

/** Semua operasi file lewat shell, bisa shell biasa atau shell Shizuku. */
final class Fs {
    static boolean shizuku = false;

    static boolean shizukuReady() {
        try {
            return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    static String q(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private static Process start(String cmd) throws Exception {
        String[] argv = {"sh", "-c", cmd + " 2>&1"};
        if (!shizuku) return Runtime.getRuntime().exec(argv);
        java.lang.reflect.Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
        m.setAccessible(true);
        return (Process) m.invoke(null, argv, null, null);
    }

    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] b = new byte[65536];
        for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
    }

    static byte[] run(String cmd, final InputStream stdin) throws Exception {
        final Process p = start(cmd);
        Thread writer = new Thread() {
            public void run() {
                try (OutputStream out = p.getOutputStream()) {
                    if (stdin != null) copy(stdin, out);
                } catch (IOException ignored) {
                }
            }
        };
        writer.start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        copy(p.getInputStream(), out);
        int code = p.waitFor();
        writer.join();
        if (code != 0) throw new IOException(out.size() > 0 ? out.toString("UTF-8").trim() : "Gagal, kode " + code);
        return out.toByteArray();
    }

    static String sh(String cmd) throws Exception {
        return new String(run(cmd, null), "UTF-8");
    }

    static byte[] read(String path) throws Exception {
        if (new File(path).length() > 1024 * 1024) throw new IOException("File lebih dari 1 MB, terlalu besar untuk editor");
        byte[] data = run("head -c 1048577 " + q(path), null);
        if (data.length > 1048576) throw new IOException("File lebih dari 1 MB, terlalu besar untuk editor");
        return data;
    }

    static void write(String path, String text) throws Exception {
        run("cat > " + q(path), new ByteArrayInputStream(text.getBytes("UTF-8")));
    }
}
