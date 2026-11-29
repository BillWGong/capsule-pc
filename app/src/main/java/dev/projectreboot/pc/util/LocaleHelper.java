package dev.projectreboot.pc.util;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

import dev.projectreboot.pc.data.Prefs;

public final class LocaleHelper {

    private LocaleHelper() {
    }

    public static Context wrap(Context base) {
        String lang = new Prefs(base).language();
        if ("system".equals(lang)) return base;
        Locale locale = "zh".equals(lang) ? Locale.SIMPLIFIED_CHINESE : Locale.ENGLISH;
        Locale.setDefault(locale);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(locale);
        cfg.setLayoutDirection(locale);
        return base.createConfigurationContext(cfg);
    }
}
