package com.fileku;

import android.util.JsonReader;
import android.util.JsonToken;
import android.util.Xml;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import org.luaj.vm2.*;
import org.luaj.vm2.lib.DebugLib;
import org.luaj.vm2.lib.ZeroArgFunction;
import org.luaj.vm2.lib.jse.JsePlatform;
import org.xmlpull.v1.XmlPullParser;

/** Tes error untuk JSON, XML, HTML, dan Lua. */
final class Checker {
    static String json(String text) throws Exception {
        try (JsonReader r = new JsonReader(new StringReader(text))) {
            value(r, 0);
            if (r.peek() != JsonToken.END_DOCUMENT) return "ERROR: ada teks berlebih setelah JSON";
            return "JSON valid, tidak ada error";
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    private static void value(JsonReader r, int depth) throws IOException {
        if (depth > 200) throw new IOException("JSON terlalu dalam");
        switch (r.peek()) {
            case BEGIN_OBJECT:
                r.beginObject();
                while (r.hasNext()) { r.nextName(); value(r, depth + 1); }
                r.endObject();
                break;
            case BEGIN_ARRAY:
                r.beginArray();
                while (r.hasNext()) value(r, depth + 1);
                r.endArray();
                break;
            case STRING: r.nextString(); break;
            case NUMBER: r.nextString(); break;
            case BOOLEAN: r.nextBoolean(); break;
            case NULL: r.nextNull(); break;
            default: throw new IOException("Nilai JSON tidak lengkap");
        }
    }

    static String xml(String text) {
        try {
            XmlPullParser p = Xml.newPullParser();
            p.setInput(new StringReader(text));
            while (p.next() != XmlPullParser.END_DOCUMENT) { }
            return "XML valid, tidak ada error";
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    /** Cek tag yang tidak ditutup. Error JavaScript muncul di pratinjau. */
    static String html(String text) {
        String clean = blank(text, "(?s)<!--.*?-->");
        clean = blank(clean, "(?is)(?<=<script\\b[^>]{0,500}>).*?(?=</script>)");
        clean = blank(clean, "(?is)(?<=<style\\b[^>]{0,500}>).*?(?=</style>)");
        Set<String> empty = new HashSet<>(Arrays.asList("area", "base", "br", "col", "embed", "hr", "img", "input",
                "link", "meta", "source", "track", "wbr", "param"));
        Set<String> optional = new HashSet<>(Arrays.asList("p", "li", "tr", "td", "th", "option", "dt", "dd",
                "thead", "tbody", "tfoot", "html", "head", "body"));
        Matcher m = Pattern.compile("<(/?)([a-zA-Z][a-zA-Z0-9:-]*)((?:\"[^\"]*\"|'[^']*'|[^'\">])*)>").matcher(clean);
        Deque<String> open = new ArrayDeque<>();
        Deque<Integer> lines = new ArrayDeque<>();
        StringBuilder errors = new StringBuilder();
        int line = 1, last = 0;
        while (m.find()) {
            for (; last < m.start(); last++) if (clean.charAt(last) == '\n') line++;
            String tag = m.group(2).toLowerCase(Locale.ROOT);
            if (m.group(1).isEmpty()) {
                if (!empty.contains(tag) && !m.group(3).endsWith("/")) { open.push(tag); lines.push(line); }
            } else if (!open.contains(tag)) {
                errors.append("Baris ").append(line).append(": </").append(tag).append("> tidak punya pembuka\n");
            } else {
                while (true) {
                    String top = open.pop();
                    int at = lines.pop();
                    if (top.equals(tag)) break;
                    if (!optional.contains(top)) errors.append("Baris ").append(at).append(": <").append(top).append("> belum ditutup\n");
                }
            }
        }
        while (!open.isEmpty()) {
            String top = open.pop();
            int at = lines.pop();
            if (!optional.contains(top)) errors.append("Baris ").append(at).append(": <").append(top).append("> belum ditutup\n");
        }
        return errors.length() == 0 ? "Struktur tag HTML oke" : "ERROR:\n" + errors;
    }

    /** Kosongkan bagian yang cocok tapi pertahankan nomor baris. */
    private static String blank(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        StringBuffer out = new StringBuffer();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(m.group().replaceAll("[^\n]", " ")));
        m.appendTail(out);
        return out.toString();
    }

    private static final class Timeout extends Error {
        Timeout() { super("Script dihentikan: terlalu lama (mungkin loop tanpa akhir)"); }
    }

    static String lua(String code) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            PrintStream out = new PrintStream(bytes, true, "UTF-8");
            Globals g = JsePlatform.standardGlobals();
            g.STDOUT = out;
            g.STDERR = out;
            g.load(new DebugLib());
            g.get("os").set("exit", LuaValue.NIL);
            final long end = System.currentTimeMillis() + 5000;
            LuaValue stop = new ZeroArgFunction() {
                public LuaValue call() {
                    if (System.currentTimeMillis() > end || bytes.size() > 100000) throw new Timeout();
                    return NIL;
                }
            };
            g.get("debug").get("sethook").invoke(LuaValue.varargsOf(new LuaValue[]{
                    stop, LuaValue.valueOf(""), LuaValue.valueOf(10000)}));
            g.load(code, "script").call();
            return "Lua jalan tanpa error\n\n" + bytes.toString("UTF-8");
        } catch (Throwable t) {
            return "ERROR: " + t.getMessage() + "\n\n" + bytes;
        }
    }
}
