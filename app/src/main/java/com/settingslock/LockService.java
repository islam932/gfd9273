package com.settingslock;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;

import java.util.HashSet;
import java.util.Set;

public class LockService extends AccessibilityService {
    private static final String SETTINGS = "com.android.settings";

    // الشباك بيفضل متركّب طول الوقت وشفاف وما بياخدش لمس. وقت القفل بس بنغيّر الفلاجز ونظهر المحتوى.
    private static final int HIDDEN = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
    private static final int LOCKED = WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;

    private final Set<String> neutral = new HashSet<>();
    private final Handler h = new Handler(Looper.getMainLooper());
    private Prefs prefs;
    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private LockView view;
    private boolean attached, shown, unlocked;
    private String lastPkg = "";
    private long quietUntil;

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            unlocked = false;
            refreshNeutral();
            if (prefs.hasPin() && SETTINGS.equals(lastPkg) && !shown
                    && System.currentTimeMillis() >= prefs.allowUntil()) {
                show(prefs.block());
            }
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        prefs = new Prefs(this);
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        refreshNeutral();
        view = new LockView(this, prefs, new LockView.Callback() {
            @Override public void onUnlocked() {
                unlocked = true;
                hide();
            }
            @Override public void onHome() {
                quietUntil = System.currentTimeMillis() + 800;
                performGlobalAction(GLOBAL_ACTION_HOME);
                h.postDelayed(() -> { unlocked = false; if (shown) hide(); }, 500);
            }
        });
        lp = new WindowManager.LayoutParams(-1, -1,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, HIDDEN, PixelFormat.TRANSLUCENT);
        try {
            wm.addView(view, lp);
            attached = true;
        } catch (Exception ignored) { }
        registerReceiver(rx, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (prefs == null || e == null || e.getPackageName() == null
                || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        String pkg = e.getPackageName().toString();
        if (neutral.contains(pkg)) return;
        lastPkg = pkg;

        if (!prefs.hasPin()) {
            if (shown) hide();
            return;
        }
        long now = System.currentTimeMillis();
        if (SETTINGS.equals(pkg)) {
            if (shown || unlocked || now < quietUntil || now < prefs.allowUntil()) return;
            show(prefs.block());
        } else {
            unlocked = false;
            if (shown) hide();
        }
    }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        try { unregisterReceiver(rx); } catch (Exception ignored) { }
        if (attached) {
            try { wm.removeView(view); } catch (Exception ignored) { }
            attached = false;
        }
        super.onDestroy();
    }

    private void show(boolean kick) {
        if (!attached) return;
        shown = true;
        try {
            view.open(prefs.block());
            lp.flags = LOCKED;
            wm.updateViewLayout(view, lp);
        } catch (Exception ex) {
            shown = false;
            return;
        }
        if (kick) {
            quietUntil = System.currentTimeMillis() + 800;
            performGlobalAction(GLOBAL_ACTION_HOME);
        }
    }

    private void hide() {
        shown = false;
        try {
            view.close();
            lp.flags = HIDDEN;
            wm.updateViewLayout(view, lp);
        } catch (Exception ignored) { }
    }

    /** حاجات مش بتعتبر "خروج" من الإعدادات: الكيبورد، شريط الإشعارات، تطبيقنا. */
    private void refreshNeutral() {
        neutral.clear();
        neutral.add(getPackageName());
        neutral.add("com.android.systemui");
        neutral.add("android");
        neutral.add("com.samsung.android.app.cocktailbarservice");
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            for (InputMethodInfo i : imm.getEnabledInputMethodList()) neutral.add(i.getPackageName());
        } catch (Exception ignored) { }
    }
}
