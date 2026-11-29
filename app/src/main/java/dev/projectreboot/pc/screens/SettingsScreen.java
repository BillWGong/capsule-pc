package dev.projectreboot.pc.screens;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.projectreboot.pc.MainActivity;
import dev.projectreboot.pc.R;
import dev.projectreboot.pc.data.LogStore;
import dev.projectreboot.pc.engine.EngineManager;
import dev.projectreboot.pc.smart.HostProfile;
import dev.projectreboot.pc.smart.SmartVm;
import dev.projectreboot.pc.ui.Theme;
import dev.projectreboot.pc.ui.Ui;
import dev.projectreboot.pc.util.Format;

public final class SettingsScreen {

    private SettingsScreen() {
    }

    public static View build(MainActivity a) {
        Theme t = a.theme;
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(t.bg);
        Ui.pad(root, Ui.contentPad(a), 14, Ui.contentPad(a), 28);
        scroll.addView(root, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));

        root.addView(Ui.header(a, t, a.getString(R.string.settings_title),
                a.getString(R.string.settings_subtitle)));

        EngineManager.Status engine = a.engineStatus();
        HostProfile host = SmartVm.host(a);

        section(a, root, t, a.getString(R.string.settings_section_general), 26);
        LinearLayout general = group(a, t);
        general.addView(row(a, t, R.drawable.ic_language, a.getString(R.string.settings_language),
                languageLabel(a), () -> chooseLanguage(a)));
        general.addView(Ui.divider(a, t));
        general.addView(row(a, t, R.drawable.ic_theme, a.getString(R.string.settings_theme),
                themeLabel(a), () -> chooseTheme(a)));
        root.addView(general);

        section(a, root, t, a.getString(R.string.settings_section_runtime), 24);
        LinearLayout runtime = group(a, t);
        runtime.addView(row(a, t, R.drawable.ic_engine, a.getString(R.string.settings_engine),
                engine.available ? a.getString(R.string.settings_engine_value_ready)
                        : a.getString(R.string.settings_engine_value_missing),
                () -> showEngine(a, engine, host)));
        runtime.addView(Ui.divider(a, t));
        runtime.addView(row(a, t, R.drawable.ic_disk, a.getString(R.string.settings_storage),
                a.getString(R.string.storage_free_format, Format.bytes(SmartVm.freeBytes(a))),
                () -> showStorage(a, host)));
        runtime.addView(Ui.divider(a, t));
        runtime.addView(row(a, t, R.drawable.ic_computer, a.getString(R.string.settings_device),
                shortDevice(host), () -> showDevice(a, host)));
        runtime.addView(Ui.divider(a, t));
        runtime.addView(row(a, t, R.drawable.ic_export, a.getString(R.string.passport_title),
                a.getString(R.string.passport_import), a::importPassport));
        root.addView(runtime);

        section(a, root, t, a.getString(R.string.settings_section_about), 24);
        LinearLayout about = group(a, t);
        about.addView(row(a, t, R.drawable.ic_info, a.getString(R.string.settings_about),
                a.getString(R.string.settings_about_value), () -> showAbout(a)));
        about.addView(Ui.divider(a, t));
        about.addView(row(a, t, R.drawable.ic_shield, a.getString(R.string.settings_licenses),
                a.getString(R.string.settings_licenses_value), () -> showLicenses(a)));
        root.addView(about);

        TextView footnote = Ui.text(a, "Project Reboot · 0.1.0-alpha", 11, t.text3, false);
        footnote.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = Ui.lp(Ui.MATCH, Ui.WRAP);
        flp.topMargin = Ui.dp(a, 26);
        root.addView(footnote, flp);
        return scroll;
    }

    private static void section(MainActivity a, LinearLayout root, Theme t, String label, int top) {
        TextView tv = Ui.text(a, label, 12, t.text3, true);
        tv.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP);
        lp.topMargin = Ui.dp(a, top);
        lp.bottomMargin = Ui.dp(a, 8);
        root.addView(tv, lp);
    }

    private static LinearLayout group(MainActivity a, Theme t) {
        LinearLayout g = Ui.column(a);
        g.setBackground(Ui.rounded(t.surface, Ui.dp(a, 18), t.outline, Ui.dp(a, 1)));
        return g;
    }

    private static View row(MainActivity a, Theme t, int icon, String title, String value, Runnable action) {
        LinearLayout row = Ui.row(a);
        Ui.pad(row, 16, 14, 12, 14);
        row.setClickable(true);
        row.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(Ui.withAlpha(t.text, 0.06f)),
                new android.graphics.drawable.ColorDrawable(0), null));
        row.addView(Ui.icon(a, icon, t.text2, 20));
        LinearLayout titles = Ui.column(a);
        TextView tv = Ui.text(a, title, 14.5f, t.text, false);
        TextView v = Ui.text(a, value, 12, t.text3, false);
        LinearLayout.LayoutParams vp = Ui.lp(Ui.WRAP, Ui.WRAP);
        vp.topMargin = Ui.dp(a, 1);
        titles.addView(tv);
        titles.addView(v, vp);
        LinearLayout.LayoutParams tlp = Ui.lp(0, Ui.WRAP, 1);
        tlp.leftMargin = Ui.dp(a, 14);
        row.addView(titles, tlp);
        row.addView(Ui.icon(a, R.drawable.ic_chevron, t.text3, 18));
        row.setOnClickListener(v1 -> action.run());
        return row;
    }

    private static String languageLabel(MainActivity a) {
        String l = a.prefs.language();
        if ("zh".equals(l)) return a.getString(R.string.settings_language_value_zh);
        if ("en".equals(l)) return a.getString(R.string.settings_language_value_en);
        return a.getString(R.string.settings_language_value_system);
    }

    private static String themeLabel(MainActivity a) {
        String m = a.prefs.theme();
        if ("light".equals(m)) return a.getString(R.string.settings_theme_value_light);
        if ("dark".equals(m)) return a.getString(R.string.settings_theme_value_dark);
        return a.getString(R.string.settings_theme_value_system);
    }

    private static void chooseLanguage(MainActivity a) {
        Ui.DialogSheet s = Ui.sheet(a, a.theme, a.getString(R.string.language_dialog));
        String cur = a.prefs.language();
        addOption(a, s, a.getString(R.string.settings_language_value_system), "system".equals(cur), () -> {
            a.prefs.setLanguage("system");
            a.recreate();
        });
        addOption(a, s, a.getString(R.string.settings_language_value_zh), "zh".equals(cur), () -> {
            a.prefs.setLanguage("zh");
            a.recreate();
        });
        addOption(a, s, a.getString(R.string.settings_language_value_en), "en".equals(cur), () -> {
            a.prefs.setLanguage("en");
            a.recreate();
        });
    }

    private static void chooseTheme(MainActivity a) {
        Ui.DialogSheet s = Ui.sheet(a, a.theme, a.getString(R.string.theme_dialog));
        String cur = a.prefs.theme();
        addOption(a, s, a.getString(R.string.settings_theme_value_system), "system".equals(cur), () -> {
            a.prefs.setTheme("system");
            a.recreate();
        });
        addOption(a, s, a.getString(R.string.settings_theme_value_light), "light".equals(cur), () -> {
            a.prefs.setTheme("light");
            a.recreate();
        });
        addOption(a, s, a.getString(R.string.settings_theme_value_dark), "dark".equals(cur), () -> {
            a.prefs.setTheme("dark");
            a.recreate();
        });
    }

    private static void addOption(MainActivity a, Ui.DialogSheet s, String label, boolean selected,
                                  Runnable action) {
        Theme t = a.theme;
        LinearLayout row = Ui.row(a);
        Ui.pad(row, 22, 14, 22, 14);
        TextView tv = Ui.text(a, label, 15, t.text, selected);
        row.addView(tv, Ui.lp(0, Ui.WRAP, 1));
        if (selected) row.addView(Ui.icon(a, R.drawable.ic_check, t.primary, 20));
        row.setClickable(true);
        row.setOnClickListener(v -> {
            s.dismiss();
            action.run();
        });
        s.add(row, Ui.lp(Ui.MATCH, Ui.WRAP));
    }

    private static void showEngine(MainActivity a, EngineManager.Status e, HostProfile host) {
        Theme t = a.theme;
        Ui.DialogSheet s = Ui.sheet(a, t, a.getString(R.string.settings_engine));
        LinearLayout body = Ui.column(a);
        Ui.pad(body, 22, 4, 22, 8);
        body.addView(Ui.text(a, e.available ? a.getString(R.string.settings_engine_value_ready)
                        : a.getString(R.string.settings_engine_value_missing),
                16, e.available ? t.success : t.warning, true));
        TextView desc = Ui.text(a, e.available ? a.getString(R.string.runner_connected)
                : a.getString(R.string.settings_engine_desc_missing), 13, t.text2, false);
        LinearLayout.LayoutParams dlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        dlp.topMargin = Ui.dp(a, 6);
        body.addView(desc, dlp);

        TextView abi = Ui.text(a, "ABI: " + host.abi + " · Android " + host.androidRelease,
                12, t.text3, false);
        LinearLayout.LayoutParams alp = Ui.lp(Ui.MATCH, Ui.WRAP);
        alp.topMargin = Ui.dp(a, 12);
        body.addView(abi, alp);

        TextView pathsTitle = Ui.text(a, a.getString(R.string.settings_engine_paths), 12, t.text3, true);
        LinearLayout.LayoutParams ptlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        ptlp.topMargin = Ui.dp(a, 16);
        body.addView(pathsTitle, ptlp);
        TextView paths = Ui.text(a, String.join("\n", e.checked)
                .replace("/", "/\u200B"), 11, t.text2, false);
        paths.setTypeface(Typeface.MONOSPACE);
        paths.setTextIsSelectable(true);
        paths.setBackground(Ui.rounded(t.surfaceAlt, Ui.dp(a, 10), 0, 0));
        paths.setPadding(Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));
        LinearLayout.LayoutParams plp = Ui.lp(Ui.MATCH, Ui.WRAP);
        plp.topMargin = Ui.dp(a, 6);
        body.addView(paths, plp);

        TextView expected = Ui.text(a, a.getString(R.string.runner_engine_expected), 12, t.text2, false);
        LinearLayout.LayoutParams elp = Ui.lp(Ui.MATCH, Ui.WRAP);
        elp.topMargin = Ui.dp(a, 12);
        body.addView(expected, elp);

        TextView copy = Ui.button(a, t, a.getString(R.string.common_copy), false,
                () -> copy(a, EngineManager.describe(e, a)));
        LinearLayout.LayoutParams clp = Ui.lp(Ui.WRAP, Ui.WRAP);
        clp.topMargin = Ui.dp(a, 16);
        body.addView(copy, clp);
        s.add(body);
    }

    private static void showStorage(MainActivity a, HostProfile host) {
        Theme t = a.theme;
        Ui.DialogSheet s = Ui.sheet(a, t, a.getString(R.string.settings_storage));
        LinearLayout body = Ui.column(a);
        Ui.pad(body, 22, 4, 22, 16);
        long total = 0;
        try {
            total = new android.os.StatFs(a.getFilesDir().getAbsolutePath()).getTotalBytes();
        } catch (Exception ignored) {
        }
        body.addView(Ui.text(a, a.getString(R.string.storage_format,
                Format.bytes(host.freeStorageBytes), Format.bytes(total)), 15, t.text, false));
        LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP);
        lp.topMargin = Ui.dp(a, 6);
        body.addView(Ui.text(a, "RAM " + Format.bytes(host.totalRamMb * 1024L * 1024L)
                + " · " + host.availRamMb + " MB available", 12, t.text3, false), lp);
        s.add(body);
    }

    private static void showDevice(MainActivity a, HostProfile host) {
        Theme t = a.theme;
        Ui.DialogSheet s = Ui.sheet(a, t, a.getString(R.string.settings_device));
        LinearLayout body = Ui.column(a);
        Ui.pad(body, 22, 4, 22, 16);
        body.addView(Ui.text(a, host.deviceModel, 15, t.text, true));
        LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP);
        lp.topMargin = Ui.dp(a, 6);
        body.addView(Ui.text(a, "SoC: " + host.soc + "\nABI: " + host.abi
                + "\nAndroid: " + host.androidRelease + "\nCores: " + host.cores, 13, t.text2, false), lp);
        s.add(body);
    }

    private static void showAbout(MainActivity a) {
        Theme t = a.theme;
        Ui.DialogSheet s = Ui.sheet(a, t, a.getString(R.string.about_title));
        LinearLayout body = Ui.column(a);
        Ui.pad(body, 22, 4, 22, 16);
        TextView tv = Ui.text(a, a.getString(R.string.about_body), 13, t.text2, false);
        body.addView(tv);
        LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP);
        lp.topMargin = Ui.dp(a, 14);
        body.addView(Ui.text(a, "Your PC. In your pocket.\n0.1.0-alpha · Project Reboot",
                12, t.text3, false), lp);
        s.add(body);
    }

    private static void showLicenses(MainActivity a) {
        Theme t = a.theme;
        Ui.DialogSheet s = Ui.sheet(a, t, a.getString(R.string.settings_licenses));
        LinearLayout body = Ui.column(a);
        Ui.pad(body, 22, 4, 22, 16);
        body.addView(Ui.text(a, "Reboot PC application code: Apache-2.0\n\n"
                + "QEMU: GPL-2.0. This build does not bundle QEMU binaries.\n\n"
                + "Material icon paths: Apache-2.0 (Google).\n\n"
                + "No KANG code, branding, icons, or proprietary resources are used.",
                12.5f, t.text2, false));
        s.add(body);
    }

    private static String shortDevice(HostProfile host) {
        String m = host.deviceModel;
        if (m.length() > 22) m = m.substring(0, 22) + "…";
        return m + " · " + host.abi;
    }

    private static void copy(MainActivity a, String text) {
        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Reboot PC", text));
            Ui.toast(a, a.getString(R.string.common_copied));
        }
    }
}
