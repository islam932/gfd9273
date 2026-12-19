package com.settingslock;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private Prefs prefs;
    private boolean authed;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!prefs.hasPin() || authed) panel(); else auth();
    }

    @Override
    protected void onStop() {
        authed = false;
        super.onStop();
    }

    private void auth() {
        LinearLayout r = base();
        r.addView(label("ادخل الـ PIN عشان تفتح التطبيق", 18));
        EditText e = pinField();
        r.addView(e);
        r.addView(btn("دخول", v -> {
            if (prefs.check(e.getText().toString())) {
                authed = true;
                panel();
            } else {
                e.setText("");
                toast("الـ PIN غلط");
            }
        }));
    }

    private void panel() {
        LinearLayout r = base();
        r.addView(label(serviceOn() ? "✅ الخدمة شغالة" : "❌ الخدمة مش شغالة، فعّلها من الزرار اللي تحت", 18));
        r.addView(btn("فتح إعدادات إمكانية الوصول", v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));

        r.addView(label(prefs.hasPin() ? "غيّر الـ PIN (من 4 لـ 8 أرقام):" : "اعمل PIN (من 4 لـ 8 أرقام):", 16));
        EditText e = pinField();
        r.addView(e);
        r.addView(btn("حفظ الـ PIN", v -> {
            String s = e.getText().toString();
            if (s.length() < 4 || s.length() > 8) { toast("لازم من 4 لـ 8 أرقام"); return; }
            prefs.setPin(s);
            authed = true;
            toast("اتحفظ، القفل اشتغل");
            panel();
        }));

        CheckBox cb = new CheckBox(this);
        cb.setText("وضع الطرد الفوري: الإعدادات تتقفل وترجع للرئيسية على طول (من غير PIN)");
        cb.setChecked(prefs.block());
        cb.setOnCheckedChangeListener((x, on) -> prefs.setBlock(on));
        r.addView(cb);

        r.addView(btn("اسمح بالإعدادات 3 دقايق", v -> {
            prefs.allowFor(180000L);
            toast("الإعدادات مفتوحة 3 دقايق");
        }));
        if (prefs.hasPin()) {
            r.addView(btn("مسح الـ PIN وإيقاف القفل", v -> { prefs.clearPin(); panel(); }));
        }

        r.addView(label("مهم عشان سامسونج متقفلش الخدمة:\n"
                + "• الإعدادات ← البطارية ← حدود استخدام الخلفية: شيل التطبيق من «التطبيقات النائمة» وقفل «وضع التطبيقات غير المستخدمة في السكون».\n"
                + "• البطارية للتطبيق تبقى «غير مقيّدة».\n"
                + "• من قايمة التطبيقات الأخيرة اضغط على أيقونة التطبيق واختار «إبقاء مفتوح».\n\n"
                + "لو نسيت الـ PIN: شغّل الموبايل في Safe Mode (الخدمة بتقف) أو امسح التطبيق من أيقونته في الشاشة الرئيسية.", 13));
    }

    private boolean serviceOn() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(getPackageName() + "/");
    }

    private LinearLayout base() {
        ScrollView sv = new ScrollView(this);
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(dp(20), dp(40), dp(20), dp(20));
        r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        sv.addView(r);
        setContentView(sv);
        return r;
    }

    private EditText pinField() {
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
        e.setGravity(Gravity.CENTER);
        e.setHint("● ● ● ●");
        return e;
    }

    private TextView label(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setPadding(0, dp(14), 0, dp(6));
        return t;
    }

    private Button btn(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setOnClickListener(l);
        return b;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
