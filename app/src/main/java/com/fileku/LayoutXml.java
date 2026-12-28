package com.fileku;

import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Baca/tulis layout XML sederhana yang dipahami Mode Desain: satu FrameLayout, isinya komponen lepas
 * yang posisinya diatur lewat layout_marginLeft/Top. Ini tetap XML Android biasa, jadi tidak
 * mengganggu proses build; hanya saja Mode Desain cuma mengerti bentuk sesederhana ini.
 */
final class LayoutXml {
    static final String[] ICONS = {"ic_menu_gallery", "ic_menu_camera", "ic_menu_search", "ic_menu_share",
            "ic_menu_send", "ic_menu_add", "ic_menu_delete", "ic_menu_edit", "ic_menu_info_details",
            "ic_menu_call", "ic_menu_compass", "ic_menu_directions"};

    static final class Doc {
        String background = "#121212";
        final List<Comp> comps = new ArrayList<>();
    }

    private static final String NS = "http://schemas.android.com/apk/res/android";

    static Doc load(File file) throws Exception {
        Doc doc = new Doc();
        try (Reader r = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            XmlPullParser p = Xml.newPullParser();
            p.setInput(r);
            boolean root = true;
            int ev;
            while ((ev = p.next()) != XmlPullParser.END_DOCUMENT) {
                if (ev != XmlPullParser.START_TAG) continue;
                if (root) {
                    String bg = p.getAttributeValue(NS, "background");
                    if (bg != null) doc.background = bg;
                    root = false;
                    continue;
                }
                String tag = p.getName();
                String id = idOf(p.getAttributeValue(NS, "id"));
                Comp c = new Comp(tag, id == null ? "x" : id, dp(p.getAttributeValue(NS, "layout_marginLeft")),
                        dp(p.getAttributeValue(NS, "layout_marginTop")));
                c.w = size(p.getAttributeValue(NS, "layout_width"));
                c.h = size(p.getAttributeValue(NS, "layout_height"));
                String text = p.getAttributeValue(NS, "text");
                if (text != null) c.text = text;
                String ts = p.getAttributeValue(NS, "textSize");
                if (ts != null) c.textSize = dp(ts);
                String tc = p.getAttributeValue(NS, "textColor");
                if (tc != null) c.textColor = tc;
                String bgc = p.getAttributeValue(NS, "background");
                if (bgc != null) c.bg = bgc;
                String src = p.getAttributeValue(NS, "src");
                if (src != null && src.startsWith("@android:drawable/")) c.icon = src.substring("@android:drawable/".length());
                doc.comps.add(c);
            }
        }
        return doc;
    }

    private static String idOf(String raw) {
        if (raw == null) return null;
        int i = raw.indexOf('/');
        return i < 0 ? raw : raw.substring(i + 1);
    }

    private static int dp(String raw) {
        if (raw == null) return 0;
        try { return Integer.parseInt(raw.replaceAll("[^0-9-]", "")); } catch (Exception e) { return 0; }
    }

    private static int size(String raw) {
        if (raw == null || raw.equals("wrap_content")) return -2;
        if (raw.equals("match_parent")) return -1;
        return dp(raw);
    }

    private static String size(int v) {
        return v == -2 ? "wrap_content" : v == -1 ? "match_parent" : v + "dp";
    }

    static void save(File file, Doc doc) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        sb.append("<FrameLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n")
                .append("    android:layout_width=\"match_parent\" android:layout_height=\"match_parent\"\n")
                .append("    android:background=\"").append(esc(doc.background)).append("\">\n\n");
        for (Comp c : doc.comps) {
            sb.append("    <").append(c.tag).append('\n')
                    .append("        android:id=\"@+id/").append(c.id).append("\"\n")
                    .append("        android:layout_width=\"").append(size(c.w)).append("\"\n")
                    .append("        android:layout_height=\"").append(size(c.h)).append("\"\n")
                    .append("        android:layout_marginLeft=\"").append(c.x).append("dp\"\n")
                    .append("        android:layout_marginTop=\"").append(c.y).append("dp\"\n");
            if (c.tag.equals("TextView") || c.tag.equals("Button") || c.tag.equals("EditText")) {
                sb.append("        android:text=\"").append(esc(c.text)).append("\"\n")
                        .append("        android:textSize=\"").append(c.textSize).append("sp\"\n")
                        .append("        android:textColor=\"").append(esc(c.textColor)).append("\"\n");
            }
            if (c.tag.equals("ImageView")) sb.append("        android:src=\"@android:drawable/").append(c.icon).append("\"\n");
            if (!c.bg.isEmpty()) sb.append("        android:background=\"").append(esc(c.bg)).append("\"\n");
            sb.append("        />\n\n");
        }
        sb.append("</FrameLayout>\n");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            w.write(sb.toString());
        }
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
