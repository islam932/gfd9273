package com.settingslock;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;

final class Prefs {
    private final SharedPreferences sp;

    Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("lock", Context.MODE_PRIVATE);
    }

    boolean hasPin() { return sp.contains("hash"); }

    int len() { return sp.getInt("len", 4); }

    void setPin(String pin) {
        byte[] s = new byte[16];
        new SecureRandom().nextBytes(s);
        String salt = Base64.encodeToString(s, Base64.NO_WRAP);
        sp.edit().putString("salt", salt).putString("hash", hash(salt, pin)).putInt("len", pin.length()).apply();
    }

    void clearPin() { sp.edit().remove("hash").remove("salt").apply(); }

    boolean check(String pin) {
        return hash(sp.getString("salt", ""), pin).equals(sp.getString("hash", ""));
    }

    boolean block() { return sp.getBoolean("block", false); }

    void setBlock(boolean b) { sp.edit().putBoolean("block", b).apply(); }

    long allowUntil() { return sp.getLong("allow", 0L); }

    void allowFor(long ms) { sp.edit().putLong("allow", System.currentTimeMillis() + ms).apply(); }

    private static String hash(String salt, String pin) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest((salt + pin).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
