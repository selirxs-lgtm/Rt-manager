package com.fileku;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.TranslateAnimation;

/** Warna dan animasi kecil yang dipakai di seluruh aplikasi. */
final class Theme {
    static final int BG = Color.parseColor("#0F1115");
    static final int SURFACE = Color.parseColor("#1B1F27");
    static final int SURFACE_ALT = Color.parseColor("#242933");
    static final int PRIMARY = Color.parseColor("#6C5CE7");
    static final int PRIMARY_DARK = Color.parseColor("#4834D4");
    static final int ACCENT = Color.parseColor("#00D9C0");
    static final int TEXT = Color.parseColor("#F5F6FA");
    static final int TEXT_DIM = Color.parseColor("#9AA0AC");
    static final int DANGER = Color.parseColor("#FF6B6B");
    static final int APK = Color.parseColor("#FFB86C");

    // Warna kategori blok, dipakai di mode blok (BlockActivity)
    static final int BLOCK_TAMPILAN = Color.parseColor("#2D6CDF");
    static final int BLOCK_PESAN = Color.parseColor("#9B59B6");
    static final int BLOCK_VARIABEL = Color.parseColor("#E67E22");
    static final int BLOCK_KONTROL = Color.parseColor("#27AE60");
    static final int BLOCK_LAINNYA = Color.parseColor("#636E72");

    static int dp(Activity a, int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, a.getResources().getDisplayMetrics());
    }

    private static GradientDrawable rounded(int color, float radiusDp, Activity a) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusDp * a.getResources().getDisplayMetrics().density);
        return d;
    }

    static android.graphics.drawable.Drawable pill(Activity a, int fill, int ripple) {
        GradientDrawable base = rounded(fill, 14, a);
        return new RippleDrawable(ColorStateList.valueOf(ripple), base, null);
    }

    static android.graphics.drawable.Drawable card(Activity a) {
        return rounded(SURFACE, 16, a);
    }

    /** Latar baris blok: kartu gelap dengan garis tipis warna kategori di kiri. */
    static android.graphics.drawable.Drawable blockRow(Activity a, int categoryColor) {
        GradientDrawable fill = rounded(SURFACE_ALT, 12, a);
        GradientDrawable stroke = rounded(SURFACE_ALT, 12, a);
        stroke.setStroke(Math.max(1, (int) (2 * a.getResources().getDisplayMetrics().density)), categoryColor);
        android.graphics.drawable.LayerDrawable layer = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{fill, stroke});
        return new RippleDrawable(ColorStateList.valueOf(0x30FFFFFF), layer, null);
    }

    static android.graphics.drawable.Drawable row(Activity a) {
        GradientDrawable base = new GradientDrawable();
        base.setColor(SURFACE);
        return new RippleDrawable(ColorStateList.valueOf(0x306C5CE7), base, null);
    }

    static android.graphics.drawable.Drawable bar(Activity a) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{PRIMARY, PRIMARY_DARK});
        return d;
    }

    /** Sedikit mengecil saat ditekan, lalu kembali normal; cuma kosmetik. */
    @SuppressLint("ClickableViewAccessibility")
    static void pressFeedback(final View v) {
        v.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(80).start();
            else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL)
                view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
            return false;
        });
    }

    static void fadeIn(View v) {
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(260).start();
    }

    static void slideFadeIn(View v, int delayMs) {
        v.setAlpha(0f);
        v.setTranslationY(dp((Activity) v.getContext(), 14));
        v.animate().alpha(1f).translationY(0).setStartDelay(delayMs).setDuration(260)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    /** Tampilkan tiap anak sebuah ViewGroup satu per satu, dari atas ke bawah. */
    static void staggerChildren(ViewGroup group) {
        int n = group.getChildCount();
        for (int i = 0; i < n; i++) slideFadeIn(group.getChildAt(i), i * 30);
    }

    static Animation enterRight() {
        AnimationSet set = new AnimationSet(true);
        TranslateAnimation t = new TranslateAnimation(Animation.RELATIVE_TO_SELF, 0.08f, Animation.RELATIVE_TO_SELF, 0,
                Animation.RELATIVE_TO_SELF, 0, Animation.RELATIVE_TO_SELF, 0);
        t.setDuration(220);
        set.addAnimation(t);
        set.addAnimation(new AlphaAnimation(0f, 1f));
        set.setDuration(220);
        set.setInterpolator(new DecelerateInterpolator());
        return set;
    }
}
