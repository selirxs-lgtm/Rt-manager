package com.fileku;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.File;
import java.util.*;

/** Mode Blok: susun logika aplikasi dari blok siap pakai, seperti Logic di Sketchware. */
public class BlockActivity extends Activity {
    private File project;
    private File mainJava;
    private BlocksDoc doc;
    private List<Comp> comps = new ArrayList<>();
    private String currentEvent = "onCreate";
    private LinearLayout eventsBox;
    private Button eventButton;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        project = new File(getIntent().getStringExtra("project"));
        mainJava = new File(getIntent().getStringExtra("mainJava"));

        LinearLayout root = Ui.column(this);
        LinearLayout bar = Ui.bar(this, root);
        eventButton = Ui.button(this, bar, "Event: onCreate", this::pickEvent);
        Ui.button(this, bar, "Variabel", this::manageVars);
        Ui.accentButton(this, bar, "Simpan", this::save);
        Theme.staggerChildren(bar);

        ScrollView scroll = new ScrollView(this);
        eventsBox = new LinearLayout(this);
        eventsBox.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dp(this, 14);
        eventsBox.setPadding(pad, pad, pad, Theme.dp(this, 80));
        scroll.addView(eventsBox);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        Ui.work(this, "Membuka...", () -> {
            doc = BlocksDoc.load(project);
            File layout = new File(project, "res/layout/main.xml");
            if (layout.exists()) comps = LayoutXml.load(layout).comps;
            return "";
        }, r -> renderEvent());
    }

    // ---------- Event ----------

    private String eventLabel(String key) {
        if (key.equals("onCreate")) return "Saat aplikasi dibuka";
        if (key.startsWith("click_")) return "Saat " + key.substring(6) + " diklik";
        return key;
    }

    private void pickEvent() {
        List<String> keys = new ArrayList<>(doc.events.keySet());
        List<String> labels = new ArrayList<>();
        for (String k : keys) labels.add(eventLabel(k));
        labels.add("+ Event baru (klik komponen)");
        Ui.menu(this, "Pilih event", labels.toArray(new String[0]), (d, which) -> {
            if (which == keys.size()) addClickEvent();
            else { currentEvent = keys.get(which); renderEvent(); }
        });
    }

    private void addClickEvent() {
        if (comps.isEmpty()) { Ui.show(this, "Belum ada komponen", "Tambah komponen dulu di Mode Desain"); return; }
        String[] ids = new String[comps.size()];
        for (int i = 0; i < comps.size(); i++) ids[i] = comps.get(i).id;
        Ui.menu(this, "Saat komponen ini diklik", ids, (d, which) -> {
            String key = "click_" + ids[which];
            if (!doc.events.containsKey(key)) doc.events.put(key, new ArrayList<>());
            currentEvent = key;
            renderEvent();
        });
    }

    private void renderEvent() {
        eventButton.setText("Event: " + eventLabel(currentEvent));
        eventsBox.removeAllViews();
        renderList(eventsBox, doc.events.get(currentEvent), 0);
    }

    // ---------- Daftar blok (rekursif) ----------

    private LinearLayout indentBox(int indent) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Theme.dp(this, indent * 18), 0, 0, 0);
        return box;
    }

    private void renderList(LinearLayout container, List<Block> list, int indent) {
        for (int i = 0; i < list.size(); i++) {
            final Block b = list.get(i);
            final int idx = i;
            container.addView(blockRow(b, list, idx));
            if (b.hasChildren()) {
                TextView lbl = smallLabel("maka:");
                container.addView(indentWrap(lbl, indent + 1));
                LinearLayout childBox = indentBox(indent + 1);
                container.addView(childBox);
                renderList(childBox, b.children, indent + 1);
                container.addView(indentWrap(addRowButton("+ blok di dalam", () -> pickBlockType(b.children, this::renderEvent)), indent + 1));
            }
            if (b.hasElse()) {
                TextView lbl = smallLabel("lainnya:");
                container.addView(indentWrap(lbl, indent + 1));
                LinearLayout elseBox = indentBox(indent + 1);
                container.addView(elseBox);
                renderList(elseBox, b.elseChildren, indent + 1);
                container.addView(indentWrap(addRowButton("+ blok di dalam (lainnya)", () -> pickBlockType(b.elseChildren, this::renderEvent)), indent + 1));
            }
        }
        container.addView(addRowButton("+ Tambah blok", () -> pickBlockType(list, this::renderEvent)));
    }

    private View indentWrap(View v, int indent) {
        LinearLayout box = indentBox(indent);
        box.addView(v);
        return box;
    }

    private TextView smallLabel(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Theme.TEXT_DIM);
        t.setTextSize(12);
        t.setPadding(0, Theme.dp(this, 4), 0, Theme.dp(this, 2));
        return t;
    }

    private Button addRowButton(String label, Runnable action) {
        LinearLayout dummy = new LinearLayout(this);
        Button b = Ui.button(this, dummy, label, action);
        dummy.removeView(b);
        Ui.fullWidth(b);
        return b;
    }

    private android.view.View blockRow(final Block b, final List<Block> list, final int idx) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Theme.blockRow(this, Block.color(b.type)));
        int padH = Theme.dp(this, 14), padV = Theme.dp(this, 10), margin = Theme.dp(this, 4);
        row.setPadding(padH, padV, padH, padV);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.setMargins(margin, margin, margin, margin);
        row.setLayoutParams(rowLp);

        TextView label = new TextView(this);
        label.setText(b.label());
        label.setTextColor(Theme.TEXT);
        label.setTextSize(14);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));

        row.addView(iconButton("\u25B2", () -> { if (idx > 0) { Collections.swap(list, idx, idx - 1); renderEvent(); } }));
        row.addView(iconButton("\u25BC", () -> { if (idx < list.size() - 1) { Collections.swap(list, idx, idx + 1); renderEvent(); } }));
        row.addView(iconButton("\uD83D\uDDD1", () -> Ui.confirm(this, "Hapus blok ini?", () -> { list.remove(idx); renderEvent(); })));
        Theme.slideFadeIn(row, Math.min(idx, 10) * 15);
        return row;
    }

    private TextView iconButton(String symbol, Runnable action) {
        TextView t = new TextView(this);
        t.setText(symbol);
        t.setTextColor(Theme.TEXT_DIM);
        t.setTextSize(16);
        int p = Theme.dp(this, 8);
        t.setPadding(p, p, p, p);
        t.setOnClickListener(v -> action.run());
        Theme.pressFeedback(t);
        return t;
    }

    // ---------- Tambah blok: pilih kategori lalu tipe, lalu isi parameter ----------

    private void pickBlockType(final List<Block> target, final Runnable done) {
        String[] categories = {"Tampilan", "Pesan", "Variabel", "Kontrol", "Lainnya"};
        Ui.menu(this, "Jenis blok", categories, (d, cat) -> {
            switch (cat) {
                case 0:
                    Ui.menu(this, "Tampilan", new String[]{"Ubah teks komponen", "Ubah warna latar komponen",
                            "Tampilkan komponen", "Sembunyikan komponen"}, (d2, w) -> {
                        switch (w) {
                            case 0: pickComp(null, id -> Ui.ask(this, "Teks baru (atau $namaVariabel)", "", val ->
                                    add(target, Block.of("setText", "view", id, "value", val), done))); break;
                            case 1: pickComp(null, id -> Ui.pickColor(this, "#FFFFFF", hex ->
                                    add(target, Block.of("setBg", "view", id, "color", hex), done))); break;
                            case 2: pickComp(null, id -> add(target, Block.of("setVisible", "view", id, "visible", "true"), done)); break;
                            case 3: pickComp(null, id -> add(target, Block.of("setVisible", "view", id, "visible", "false"), done)); break;
                        }
                    });
                    break;
                case 1:
                    Ui.ask(this, "Pesan (atau $namaVariabel)", "", msg -> add(target, Block.of("toast", "message", msg), done));
                    break;
                case 2:
                    if (doc.vars.isEmpty()) { Ui.show(this, "Belum ada variabel", "Buat variabel dulu lewat tombol Variabel"); break; }
                    Ui.menu(this, "Variabel", new String[]{"Set nilai variabel", "Hitung A operasi B ke variabel"}, (d2, w) -> {
                        if (w == 0) pickVar(name -> Ui.ask(this, "Nilai baru (atau $namaVariabel)", "", val ->
                                add(target, Block.of("setVar", "name", name, "value", val), done)));
                        else pickVar(name -> Ui.ask(this, "Nilai A (angka atau $var)", "0", left -> Ui.menu(this, "Operasi",
                                new String[]{"+", "-", "*", "/"}, (d3, opI) -> {
                                    String op = new String[]{"+", "-", "*", "/"}[opI];
                                    Ui.ask(this, "Nilai B (angka atau $var)", "0", right ->
                                            add(target, Block.of("mathVar", "name", name, "left", left, "op", op, "right", right), done));
                                })));
                    });
                    break;
                case 3:
                    Ui.menu(this, "Kontrol", new String[]{"Jika ... Maka", "Ulangi N kali"}, (d2, w) -> {
                        if (w == 0) newIf(target, done);
                        else Ui.ask(this, "Ulangi berapa kali? (angka atau $var)", "1", times ->
                                add(target, Block.of("repeat", "times", times), done));
                    });
                    break;
                case 4:
                    Ui.menu(this, "Lainnya", new String[]{"Buka tautan", "Tutup aplikasi"}, (d2, w) -> {
                        if (w == 0) Ui.ask(this, "Alamat tautan", "https://", url -> add(target, Block.of("openLink", "url", url), done));
                        else add(target, Block.of("finish"), done);
                    });
                    break;
            }
        });
    }

    private void newIf(List<Block> target, Runnable done) {
        Ui.menu(this, "Bandingkan apa?", new String[]{"Angka", "Teks"}, (d, k) -> {
            String kind = k == 0 ? "angka" : "teks";
            String[] cmps = k == 0 ? new String[]{"==", "!=", ">", "<", ">=", "<="} : new String[]{"==", "!="};
            Ui.ask(this, "Nilai kiri (angka/teks atau $var)", "", left ->
                    Ui.menu(this, "Perbandingan", cmps, (d2, c) -> Ui.ask(this, "Nilai kanan", "", right -> {
                        Block ifb = Block.of("if", "kind", kind, "left", left, "cmp", cmps[c], "right", right);
                        add(target, ifb, done);
                    })));
        });
    }

    private void add(List<Block> target, Block b, Runnable done) {
        target.add(b);
        done.run();
    }

    private void pickComp(String filterTag, Ui.Text onPick) {
        if (comps.isEmpty()) { Ui.show(this, "Belum ada komponen", "Tambah komponen dulu di Mode Desain"); return; }
        String[] ids = new String[comps.size()];
        for (int i = 0; i < comps.size(); i++) ids[i] = comps.get(i).id;
        Ui.menu(this, "Pilih komponen", ids, (d, w) -> onPick.ok(ids[w]));
    }

    private void pickVar(Ui.Text onPick) {
        String[] names = new String[doc.vars.size()];
        for (int i = 0; i < doc.vars.size(); i++) names[i] = doc.vars.get(i).name + " (" + doc.vars.get(i).type + ")";
        Ui.menu(this, "Pilih variabel", names, (d, w) -> onPick.ok(doc.vars.get(w).name));
    }

    // ---------- Variabel ----------

    private void manageVars() {
        String[] items = new String[doc.vars.size() + 1];
        for (int i = 0; i < doc.vars.size(); i++) {
            BlocksDoc.Var v = doc.vars.get(i);
            items[i] = v.name + " (" + v.type + ") = " + v.init;
        }
        items[doc.vars.size()] = "+ Tambah variabel";
        Ui.menu(this, "Variabel", items, (d, w) -> {
            if (w == doc.vars.size()) addVar();
            else Ui.menu(this, items[w], new String[]{"Hapus"}, (d2, w2) -> { doc.vars.remove(w); });
        });
    }

    private void addVar() {
        Ui.ask(this, "Nama variabel", "", name -> {
            if (!name.matches("[a-zA-Z][a-zA-Z0-9_]*") || doc.varExists(name)) {
                Ui.show(this, "Nama salah", "Harus diawali huruf, tanpa spasi, dan belum dipakai");
                return;
            }
            Ui.menu(this, "Jenis variabel", new String[]{"Angka", "Teks"}, (d, k) -> {
                String type = k == 0 ? "angka" : "teks";
                Ui.ask(this, "Nilai awal", k == 0 ? "0" : "", init -> doc.vars.add(new BlocksDoc.Var(name, type, init)));
            });
        });
    }

    // ---------- Simpan ----------

    private void save() {
        Ui.work(this, "Menyimpan dan menulis kode...", () -> {
            doc.save(project);
            Codegen.apply(mainJava, doc);
            return "";
        }, r -> Toast.makeText(this, "Tersimpan", Toast.LENGTH_SHORT).show());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        save();
        finish();
    }
}
