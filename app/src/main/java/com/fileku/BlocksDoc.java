package com.fileku;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Seluruh data mode blok sebuah project: daftar variabel + blok tiap event. Disimpan sebagai blocks.json. */
final class BlocksDoc {
    static final class Var {
        String name, type, init;
        Var(String name, String type, String init) { this.name = name; this.type = type; this.init = init; }
    }

    final List<Var> vars = new ArrayList<>();
    final LinkedHashMap<String, List<Block>> events = new LinkedHashMap<>();

    static File file(File project) { return new File(project, "blocks.json"); }

    static BlocksDoc load(File project) throws Exception {
        BlocksDoc doc = new BlocksDoc();
        File f = file(project);
        if (!f.exists()) {
            doc.events.put("onCreate", new ArrayList<>());
            return doc;
        }
        JSONObject root = new JSONObject(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
        JSONArray vs = root.optJSONArray("vars");
        if (vs != null) for (int i = 0; i < vs.length(); i++) {
            JSONObject v = vs.getJSONObject(i);
            doc.vars.add(new Var(v.getString("name"), v.getString("type"), v.optString("init", "")));
        }
        JSONObject ev = root.optJSONObject("events");
        if (ev != null) {
            Iterator<String> keys = ev.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                JSONArray arr = ev.getJSONArray(k);
                List<Block> list = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) list.add(Block.fromJson(arr.getJSONObject(i)));
                doc.events.put(k, list);
            }
        }
        if (!doc.events.containsKey("onCreate")) doc.events.put("onCreate", new ArrayList<>());
        return doc;
    }

    void save(File project) throws Exception {
        JSONObject root = new JSONObject();
        JSONArray vs = new JSONArray();
        for (Var v : vars) {
            JSONObject o = new JSONObject();
            o.put("name", v.name); o.put("type", v.type); o.put("init", v.init);
            vs.put(o);
        }
        root.put("vars", vs);
        JSONObject ev = new JSONObject();
        for (Map.Entry<String, List<Block>> e : events.entrySet()) {
            JSONArray arr = new JSONArray();
            for (Block b : e.getValue()) arr.put(b.toJson());
            ev.put(e.getKey(), arr);
        }
        root.put("events", ev);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file(project)), StandardCharsets.UTF_8)) {
            w.write(root.toString(2));
        }
    }

    boolean varExists(String name) {
        for (Var v : vars) if (v.name.equals(name)) return true;
        return false;
    }
}
