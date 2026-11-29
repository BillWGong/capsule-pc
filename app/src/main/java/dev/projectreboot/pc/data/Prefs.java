package dev.projectreboot.pc.data;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("reboot_prefs", Context.MODE_PRIVATE);
    }

    public String language() {
        return sp.getString("language", "system");
    }

    public void setLanguage(String v) {
        sp.edit().putString("language", v).apply();
    }

    public String theme() {
        return sp.getString("theme", "system");
    }

    public void setTheme(String v) {
        sp.edit().putString("theme", v).apply();
    }
}
