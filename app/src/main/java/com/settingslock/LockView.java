package com.settingslock;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** شاشة القفل: بتتبني مرة واحدة وبتفضل جاهزة، فبتظهر في فريم واحد بدون أي إنشاء Activity. */
final class LockView extends FrameLayout {
    interface Callback {
        void onUnlocked();
        void onHome();
    }

    private static final String TITLE = "الإعدادات مقفولة";

    private final Prefs prefs;
    private final Callback cb;
    private final LinearLayout content;
    private final LinearLayout pad;
    private final TextView title;
    private final TextView dots;
    private final StringBuilder input = new StringBuilder();
    private final Handler h = new Handler(Looper.getMainLooper());
    private int fails;
    private boolean frozen;

    LockView(Context c, Prefs prefs, Callback cb) {
        super(c);
        this.prefs = prefs;
        this.cb = cb;
        setFocusable(true);
        setFocusableInTouchMode(true);

        content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        content.setBackgroundColor(0xFF0F1115);
        content.setClickable(true);
        content.setVisibility(INVISIBLE);
        addView(content, new FrameLayout.LayoutParams(-1, -1));

        title = label(c, TITLE, 22, Color.WHITE);
        title.setPadding(dp(24), 0, dp(24), dp(12));
        dots = label(c, "", 26, 0xFF8FA3FF);
        dots.setPadding(0, 0, 0, dp(20));
        content.addView(title);
        content.addView(dots);

        pad = new LinearLayout(c);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"H", "0", "D"}};
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(c);
            for (String k : r) row.addView(key(c, k));
            pad.addView(row);
        }
        content.addView(pad);
        render();
    }

    void open(boolean block) {
        input.setLength(0);
        render();
        int vis = block ? GONE : VISIBLE;
        pad.setVisibility(vis);
        dots.setVisibility(vis);
        if (!frozen) {
            title.setText(block ? "الإعدادات مقفولة\nافتحها مؤقتًا من تطبيق «قفل الإعدادات»" : TITLE);
        }
        content.setVisibility(VISIBLE);
        requestFocus();
    }

    void close() {
        content.setVisibility(INVISIBLE);
        input.setLength(0);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP && content.getVisibility() == VISIBLE) cb.onHome();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    private void tap(String k) {
        if (frozen) return;
        if (k.equals("H")) { cb.onHome(); return; }
        if (k.equals("D")) {
            if (input.length() > 0) input.setLength(input.length() - 1);
            render();
            return;
        }
        if (input.length() >= prefs.len()) return;
        input.append(k);
        render();
        if (input.length() == prefs.len()) {
            if (prefs.check(input.toString())) {
                fails = 0;
                cb.onUnlocked();
            } else {
                fails++;
                input.setLength(0);
                render();
                wrong();
            }
        }
    }

    private void wrong() {
        if (fails >= 5) {
            frozen = true;
            title.setText("استنى 30 ثانية");
            h.postDelayed(() -> { frozen = false; fails = 0; title.setText(TITLE); }, 30000);
        } else {
            title.setText("الـ PIN غلط");
            h.postDelayed(() -> { if (!frozen) title.setText(TITLE); }, 1200);
        }
    }

    private void render() {
        StringBuilder sb = new StringBuilder();
        int n = prefs.len();
        for (int i = 0; i < n; i++) sb.append(i < input.length() ? "● " : "○ ");
        dots.setText(sb.toString().trim());
    }

    private View key(Context c, String k) {
        boolean home = k.equals("H");
        TextView t = new TextView(c);
        t.setText(k.equals("D") ? "⌫" : home ? "خروج" : k);
        t.setTextColor(Color.WHITE);
        t.setTextSize(home ? 15 : 26);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(home ? 0xFF2A1F26 : 0xFF1E2430);
        t.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(72), dp(72));
        lp.setMargins(dp(12), dp(8), dp(12), dp(8));
        t.setLayoutParams(lp);
        // الضغط بيتسجل لحظة اللمس (DOWN) مش لحظة الرفع، عشان يبقى أسرع
        t.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                v.setAlpha(0.55f);
                tap(k);
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(1f);
            }
            return true;
        });
        return t;
    }

    private TextView label(Context c, String s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
