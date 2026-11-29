package dev.projectreboot.pc.ui;

import android.content.Context;
import android.content.res.Configuration;

import dev.projectreboot.pc.data.Prefs;

/** Material 3 inspired palette, implemented with framework primitives only. */
public final class Theme {
    public final boolean dark;
    public final int bg;
    public final int surface;
    public final int surfaceAlt;
    public final int outline;
    public final int text;
    public final int text2;
    public final int text3;
    public final int primary;
    public final int onPrimary;
    public final int primarySoft;
    public final int onPrimarySoft;
    public final int danger;
    public final int dangerSoft;
    public final int success;
    public final int successSoft;
    public final int warning;
    public final int warningSoft;
    public final int scrim;
    public final int consoleBg;
    public final int consoleText;

    private Theme(boolean dark) {
        this.dark = dark;
        if (dark) {
            bg = 0xFF0D0E11;
            surface = 0xFF16181D;
            surfaceAlt = 0xFF20232A;
            outline = 0xFF2B2F37;
            text = 0xFFF1F3F7;
            text2 = 0xFFA6ADB8;
            text3 = 0xFF767D88;
            primary = 0xFF7AA2FF;
            onPrimary = 0xFF0A1B3D;
            primarySoft = 0xFF1B2740;
            onPrimarySoft = 0xFFB9CCFF;
            danger = 0xFFFF8A8A;
            dangerSoft = 0xFF351C1F;
            success = 0xFF5BD08D;
            successSoft = 0xFF14301F;
            warning = 0xFFF2B24C;
            warningSoft = 0xFF33260F;
            scrim = 0x99000000;
            consoleBg = 0xFF0A0B0D;
            consoleText = 0xFFC9D1DC;
        } else {
            bg = 0xFFF4F5F7;
            surface = 0xFFFFFFFF;
            surfaceAlt = 0xFFEEF1F5;
            outline = 0xFFE3E6EB;
            text = 0xFF111318;
            text2 = 0xFF5F6672;
            text3 = 0xFF8B929E;
            primary = 0xFF2F6BFF;
            onPrimary = 0xFFFFFFFF;
            primarySoft = 0xFFE7EEFF;
            onPrimarySoft = 0xFF1F4FD8;
            danger = 0xFFC93737;
            dangerSoft = 0xFFFDECEC;
            success = 0xFF168A52;
            successSoft = 0xFFE3F5EB;
            warning = 0xFFA86400;
            warningSoft = 0xFFFFF3DC;
            scrim = 0x66000000;
            consoleBg = 0xFF14161A;
            consoleText = 0xFFD6DDE8;
        }
    }

    public static Theme light() {
        return new Theme(false);
    }

    public static Theme dark() {
        return new Theme(true);
    }

    public static Theme get(Context c, Prefs p) {
        String mode = p.theme();
        if ("dark".equals(mode)) return dark();
        if ("light".equals(mode)) return light();
        int night = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES ? dark() : light();
    }
}
