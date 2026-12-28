package com.fileku;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.*;

/** Satu blok logika (mode blok). Beberapa tipe punya anak blok (if/ulangi). */
final class Block {
    String type;
    final Map<String, String> p = new LinkedHashMap<>();
    final List<Block> children = new ArrayList<>();
    final List<Block> elseChildren = new ArrayList<>();

    Block(String type) { this.type = type; }

    static Block of(String type, String... kv) {
        Block b = new Block(type);
        for (int i = 0; i + 1 < kv.length; i += 2) b.p.put(kv[i], kv[i + 1]);
        return b;
    }

    boolean hasChildren() { return type.equals("if") || type.equals("repeat"); }
    boolean hasElse() { return type.equals("if"); }

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("type", type);
        o.put("p", new JSONObject(p));
        if (!children.isEmpty()) o.put("children", arr(children));
        if (!elseChildren.isEmpty()) o.put("else", arr(elseChildren));
        return o;
    }

    private static JSONArray arr(List<Block> list) throws JSONException {
        JSONArray a = new JSONArray();
        for (Block b : list) a.put(b.toJson());
        return a;
    }

    static Block fromJson(JSONObject o) throws JSONException {
        Block b = new Block(o.getString("type"));
        JSONObject p = o.optJSONObject("p");
        if (p != null) {
            Iterator<String> keys = p.keys();
            while (keys.hasNext()) { String k = keys.next(); b.p.put(k, p.getString(k)); }
        }
        fill(o.optJSONArray("children"), b.children);
        fill(o.optJSONArray("else"), b.elseChildren);
        return b;
    }

    private static void fill(JSONArray a, List<Block> out) throws JSONException {
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) out.add(fromJson(a.getJSONObject(i)));
    }

    /** Judul singkat untuk ditampilkan di daftar blok. */
    String label() {
        switch (type) {
            case "setText": return "Ubah teks " + p.get("view") + " jadi \"" + p.get("value") + "\"";
            case "setBg": return "Ubah warna latar " + p.get("view") + " jadi " + p.get("color");
            case "setVisible": return (p.get("visible").equals("true") ? "Tampilkan " : "Sembunyikan ") + p.get("view");
            case "toast": return "Tampilkan pesan \"" + p.get("message") + "\"";
            case "setVar": return "Set " + p.get("name") + " = " + p.get("value");
            case "mathVar": return "Set " + p.get("name") + " = " + p.get("left") + " " + p.get("op") + " " + p.get("right");
            case "if": return "Jika " + p.get("left") + " " + p.get("cmp") + " " + p.get("right") + " maka...";
            case "repeat": return "Ulangi " + p.get("times") + " kali...";
            case "openLink": return "Buka tautan " + p.get("url");
            case "finish": return "Tutup aplikasi";
            default: return type;
        }
    }

    static int category(String type) {
        switch (type) {
            case "setText": case "setBg": case "setVisible": return 0;
            case "toast": return 1;
            case "setVar": case "mathVar": return 2;
            case "if": case "repeat": return 3;
            default: return 4;
        }
    }

    static int color(String type) {
        switch (category(type)) {
            case 0: return Theme.BLOCK_TAMPILAN;
            case 1: return Theme.BLOCK_PESAN;
            case 2: return Theme.BLOCK_VARIABEL;
            case 3: return Theme.BLOCK_KONTROL;
            default: return Theme.BLOCK_LAINNYA;
        }
    }
}
