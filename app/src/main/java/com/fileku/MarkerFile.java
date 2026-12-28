package com.fileku;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Ganti isi di antara "// BLOCK:nama:BEGIN" dan "// BLOCK:nama:END" tanpa mengubah kode lain di file itu. */
final class MarkerFile {
    static String read(File file, String name) throws IOException {
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        int begin = text.indexOf(begin(name));
        int end = text.indexOf(end(name));
        if (begin < 0 || end < 0 || end < begin) return "";
        return text.substring(begin + begin(name).length(), end);
    }

    static void write(File file, String name, String innerCode) throws IOException {
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        String b = begin(name), e = end(name);
        int bi = text.indexOf(b), ei = text.indexOf(e);
        if (bi < 0 || ei < 0 || ei < bi)
            throw new IOException("Penanda // BLOCK:" + name + " tidak ada di file ini (mungkin dihapus saat mode ketik)");
        String updated = text.substring(0, bi + b.length()) + "\n" + innerCode + text.substring(ei);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            w.write(updated);
        }
    }

    private static String begin(String name) { return "// BLOCK:" + name + ":BEGIN"; }
    private static String end(String name) { return "// BLOCK:" + name + ":END"; }
}
