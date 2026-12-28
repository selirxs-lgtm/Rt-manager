package com.fileku;

import java.io.File;
import java.util.*;

/** Ubah BlocksDoc (mode blok) menjadi kode Java, lalu tulis ke MainActivity.java di antara penanda BLOCK. */
final class Codegen {

    private static String escape(String s) {
        StringBuilder r = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') r.append('\\').append(c);
            else if (c == '\n') r.append("\\n");
            else r.append(c);
        }
        return r.toString();
    }

    private static BlocksDoc.Var varOf(BlocksDoc doc, String name) {
        for (BlocksDoc.Var v : doc.vars) if (v.name.equals(name)) return v;
        return null;
    }

    /** raw boleh "$namaVariabel" (dibaca apa adanya) atau nilai langsung (angka atau teks). */
    private static String value(BlocksDoc doc, String raw, String kind) {
        if (raw == null) raw = "";
        if (raw.startsWith("$")) {
            String name = raw.substring(1);
            BlocksDoc.Var v = varOf(doc, name);
            if (v == null) return kind.equals("angka") ? "0" : "\"\"";
            if (kind.equals("angka")) return v.type.equals("angka") ? name : ("Integer.parseInt(" + name + ")");
            return v.type.equals("teks") ? name : ("String.valueOf(" + name + ")");
        }
        if (kind.equals("angka")) {
            try { Integer.parseInt(raw.trim()); return raw.trim(); } catch (Exception e) { return "0"; }
        }
        return "\"" + escape(raw) + "\"";
    }

    private static void line(StringBuilder sb, int indent, String s) {
        for (int i = 0; i < indent; i++) sb.append("    ");
        sb.append(s).append('\n');
    }

    private static void emit(StringBuilder sb, List<Block> blocks, BlocksDoc doc, int indent, int[] loop) {
        for (Block b : blocks) {
            switch (b.type) {
                case "setText":
                    line(sb, indent, "((android.widget.TextView) findViewById(R.id." + b.p.get("view") + ")).setText("
                            + value(doc, b.p.get("value"), "teks") + ");");
                    break;
                case "setBg":
                    line(sb, indent, "findViewById(R.id." + b.p.get("view") + ").setBackgroundColor(android.graphics.Color.parseColor(\""
                            + escape(b.p.get("color")) + "\"));");
                    break;
                case "setVisible":
                    line(sb, indent, "findViewById(R.id." + b.p.get("view") + ").setVisibility("
                            + ("true".equals(b.p.get("visible")) ? "android.view.View.VISIBLE" : "android.view.View.GONE") + ");");
                    break;
                case "toast":
                    line(sb, indent, "android.widget.Toast.makeText(MainActivity.this, " + value(doc, b.p.get("message"), "teks")
                            + ", android.widget.Toast.LENGTH_SHORT).show();");
                    break;
                case "setVar": {
                    BlocksDoc.Var v = varOf(doc, b.p.get("name"));
                    String kind = v == null ? "teks" : v.type;
                    line(sb, indent, b.p.get("name") + " = " + value(doc, b.p.get("value"), kind) + ";");
                    break;
                }
                case "mathVar":
                    line(sb, indent, b.p.get("name") + " = " + value(doc, b.p.get("left"), "angka") + " " + b.p.get("op") + " "
                            + value(doc, b.p.get("right"), "angka") + ";");
                    break;
                case "if": {
                    String kind = "teks".equals(b.p.get("kind")) ? "teks" : "angka";
                    String left = value(doc, b.p.get("left"), kind), right = value(doc, b.p.get("right"), kind);
                    String cond;
                    if (kind.equals("teks")) {
                        boolean not = "!=".equals(b.p.get("cmp"));
                        cond = (not ? "!" : "") + "(" + left + ").equals(" + right + ")";
                    } else {
                        cond = left + " " + b.p.get("cmp") + " " + right;
                    }
                    line(sb, indent, "if (" + cond + ") {");
                    emit(sb, b.children, doc, indent + 1, loop);
                    if (!b.elseChildren.isEmpty()) {
                        line(sb, indent, "} else {");
                        emit(sb, b.elseChildren, doc, indent + 1, loop);
                    }
                    line(sb, indent, "}");
                    break;
                }
                case "repeat": {
                    String var = "i" + (loop[0]++);
                    line(sb, indent, "for (int " + var + " = 0; " + var + " < " + value(doc, b.p.get("times"), "angka") + "; " + var + "++) {");
                    emit(sb, b.children, doc, indent + 1, loop);
                    line(sb, indent, "}");
                    break;
                }
                case "openLink":
                    line(sb, indent, "startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, "
                            + "android.net.Uri.parse(" + value(doc, b.p.get("url"), "teks") + ")));");
                    break;
                case "finish":
                    line(sb, indent, "finish();");
                    break;
                default:
                    line(sb, indent, "// blok tidak dikenal: " + b.type);
            }
        }
    }

    /** Tulis ulang bagian VARS, onCreate, dan METHODS di MainActivity.java sesuai isi blocks.json. */
    static void apply(File mainActivityJava, BlocksDoc doc) throws Exception {
        StringBuilder vars = new StringBuilder();
        for (BlocksDoc.Var v : doc.vars) {
            String type = v.type.equals("angka") ? "int" : "String";
            String init = v.type.equals("angka") ? (v.init == null || v.init.trim().isEmpty() ? "0" : v.init.trim())
                    : "\"" + escape(v.init == null ? "" : v.init) + "\"";
            line(vars, 1, "private " + type + " " + v.name + " = " + init + ";");
        }
        MarkerFile.write(mainActivityJava, "VARS", vars.toString());

        StringBuilder methods = new StringBuilder();
        StringBuilder createBody = new StringBuilder();
        List<Block> onCreate = doc.events.get("onCreate");
        if (onCreate != null) emit(createBody, onCreate, doc, 2, new int[]{0});
        for (Map.Entry<String, List<Block>> e : doc.events.entrySet()) {
            if (e.getKey().equals("onCreate")) continue;
            if (!e.getKey().startsWith("click_")) continue;
            String viewId = e.getKey().substring("click_".length());
            String method = "run_" + e.getKey();
            line(createBody, 2, "findViewById(R.id." + viewId + ").setOnClickListener(new android.view.View.OnClickListener() {");
            line(createBody, 3, "public void onClick(android.view.View v) { " + method + "(); }");
            line(createBody, 2, "});");
            line(methods, 1, "private void " + method + "() {");
            emit(methods, e.getValue(), doc, 2, new int[]{0});
            line(methods, 1, "}");
        }
        MarkerFile.write(mainActivityJava, "onCreate", createBody.toString());
        MarkerFile.write(mainActivityJava, "METHODS", methods.toString());
    }
}
