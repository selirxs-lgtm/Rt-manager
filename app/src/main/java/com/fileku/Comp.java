package com.fileku;

/** Satu komponen di kanvas Mode Desain. Posisi x/y dan ukuran w/h dalam dp; w/h = -2 berarti "wrap_content". */
final class Comp {
    String tag; // TextView, Button, EditText, View (Kotak), ImageView
    String id;
    int x, y, w, h;
    String text = "";
    int textSize = 16;
    String textColor = "#F5F6FA";
    String bg = "";
    String icon = "ic_menu_gallery";

    Comp(String tag, String id, int x, int y) {
        this.tag = tag;
        this.id = id;
        this.x = x;
        this.y = y;
        boolean sized = tag.equals("View") || tag.equals("ImageView");
        this.w = sized ? 100 : -2;
        this.h = sized ? 100 : -2;
    }
}
