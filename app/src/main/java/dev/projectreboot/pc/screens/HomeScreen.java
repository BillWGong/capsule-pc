package dev.projectreboot.pc.screens;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import dev.projectreboot.pc.MainActivity;
import dev.projectreboot.pc.R;
import dev.projectreboot.pc.data.SystemCatalog;
import dev.projectreboot.pc.data.Vm;
import dev.projectreboot.pc.engine.EngineManager;
import dev.projectreboot.pc.engine.RuntimeState;
import dev.projectreboot.pc.ui.Theme;
import dev.projectreboot.pc.ui.Ui;
import dev.projectreboot.pc.util.Format;

public final class HomeScreen {

    private HomeScreen() {
    }

    public static View build(MainActivity a) {
        Theme t = a.theme;
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(t.bg);
        Ui.pad(root, 20, 14, 20, 28);
        scroll.addView(root, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));

        LinearLayout headerRow = Ui.row(a);
        LinearLayout header = Ui.header(a, t, a.getString(R.string.home_title),
                a.getString(R.string.home_subtitle));
        headerRow.addView(header, Ui.lp(0, Ui.WRAP, 1));

        FrameLayout addWrap = new FrameLayout(a);
        addWrap.setBackground(Ui.rounded(t.primarySoft, Ui.dp(a, 999), 0, 0));
        ImageView add = Ui.icon(a, R.drawable.ic_add, t.onPrimarySoft, 24);
        addWrap.addView(add, new FrameLayout.LayoutParams(Ui.dp(a, 24), Ui.dp(a, 24), Gravity.CENTER));
        addWrap.setClickable(true);
        addWrap.setOnClickListener(v -> a.openCreate(null, false));
        addWrap.setContentDescription(a.getString(R.string.home_new));
        LinearLayout.LayoutParams addLp = Ui.lp(Ui.dp(a, 46), Ui.dp(a, 46));
        headerRow.addView(addWrap, addLp);
        root.addView(headerRow);

        EngineManager.Status engine = a.engineStatus();
        if (!engine.available) {
            root.addView(engineBanner(a, t), Ui.withTop(a, null, 18));
        }

        List<Vm> vms = a.machines();
        if (vms.isEmpty()) {
            root.addView(emptyState(a, t), Ui.withTop(a, null, 22));
        } else {
            TextView sectionLabel = Ui.text(a, a.getString(R.string.home_section_machines), 12, t.text3, true);
            sectionLabel.setLetterSpacing(0.08f);
            LinearLayout.LayoutParams slp = Ui.lp(Ui.MATCH, Ui.WRAP);
            slp.topMargin = Ui.dp(a, 24);
            slp.bottomMargin = Ui.dp(a, 10);
            root.addView(sectionLabel, slp);
            for (Vm vm : vms) {
                LinearLayout card = vmCard(a, t, vm, engine);
                LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, Ui.WRAP);
                clp.bottomMargin = Ui.dp(a, 12);
                root.addView(card, clp);
            }
        }

        return scroll;
    }

    private static View engineBanner(MainActivity a, Theme t) {
        LinearLayout card = Ui.card(a, t, 16);
        card.setBackground(Ui.rounded(t.warningSoft, Ui.dp(a, 18), 0, 0));
        LinearLayout row = Ui.row(a);
        ImageView icon = Ui.icon(a, R.drawable.ic_warning, t.warning, 20);
        row.addView(icon);
        TextView title = Ui.text(a, a.getString(R.string.engine_banner_title), 14, t.text, true);
        LinearLayout.LayoutParams tlp = Ui.lp(0, Ui.WRAP, 1);
        tlp.leftMargin = Ui.dp(a, 10);
        row.addView(title, tlp);
        card.addView(row);
        TextView desc = Ui.text(a, a.getString(R.string.engine_banner_desc), 12.5f, t.text2, false);
        LinearLayout.LayoutParams dlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        dlp.topMargin = Ui.dp(a, 6);
        card.addView(desc, dlp);
        TextView action = Ui.textButton(a, t, a.getString(R.string.engine_banner_action), false,
                a::openSettings);
        LinearLayout.LayoutParams alp = Ui.lp(Ui.WRAP, Ui.WRAP);
        alp.topMargin = Ui.dp(a, 4);
        card.addView(action, alp);
        return card;
    }

    private static View emptyState(MainActivity a, Theme t) {
        LinearLayout card = Ui.card(a, t, 24);
        card.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout badge = new FrameLayout(a);
        badge.setBackground(Ui.rounded(t.primarySoft, Ui.dp(a, 999), 0, 0));
        ImageView icon = Ui.icon(a, R.drawable.ic_computer, t.primary, 30);
        badge.addView(icon, new FrameLayout.LayoutParams(Ui.dp(a, 30), Ui.dp(a, 30), Gravity.CENTER));
        card.addView(badge, new LinearLayout.LayoutParams(Ui.dp(a, 64), Ui.dp(a, 64)));

        TextView title = Ui.text(a, a.getString(R.string.home_empty_title), 18, t.text, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = Ui.lp(Ui.WRAP, Ui.WRAP);
        tlp.topMargin = Ui.dp(a, 16);
        card.addView(title, tlp);

        TextView desc = Ui.text(a, a.getString(R.string.home_empty_desc), 13, t.text2, false);
        desc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        dlp.topMargin = Ui.dp(a, 6);
        card.addView(desc, dlp);

        TextView cta = Ui.button(a, t, a.getString(R.string.home_empty_cta), true,
                () -> a.openCreate(null, false));
        LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, Ui.WRAP);
        clp.topMargin = Ui.dp(a, 20);
        card.addView(cta, clp);

        TextView browse = Ui.textButton(a, t, a.getString(R.string.home_empty_browse), false,
                a::openSystems);
        LinearLayout.LayoutParams blp = Ui.lp(Ui.WRAP, Ui.WRAP);
        blp.topMargin = Ui.dp(a, 2);
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(browse, blp);
        return card;
    }

    private static LinearLayout vmCard(MainActivity a, Theme t, Vm vm, EngineManager.Status engine) {
        LinearLayout card = Ui.card(a, t, 16);
        card.setClickable(true);
        card.setOnClickListener(v -> a.openVm(vm));

        LinearLayout top = Ui.row(a);
        FrameLayout badge = new FrameLayout(a);
        badge.setBackground(Ui.rounded(SystemCatalog.badgeColor(vm.osId), Ui.dp(a, 13), 0, 0));
        TextView letter = Ui.text(a, SystemCatalog.badge(vm.osId), 13, Color.WHITE, true);
        badge.addView(letter, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.CENTER));
        top.addView(badge, new LinearLayout.LayoutParams(Ui.dp(a, 46), Ui.dp(a, 46)));

        LinearLayout titles = Ui.column(a);
        TextView name = Ui.text(a, vm.name, 16, t.text, true);
        TextView spec = Ui.text(a, a.getString(R.string.vm_spec_format, vm.cores, vm.ramMb, vm.diskGb),
                12, t.text2, false);
        LinearLayout.LayoutParams sp = Ui.lp(Ui.WRAP, Ui.WRAP);
        sp.topMargin = Ui.dp(a, 1);
        titles.addView(name);
        titles.addView(spec, sp);
        LinearLayout.LayoutParams tlp = Ui.lp(0, Ui.WRAP, 1);
        tlp.leftMargin = Ui.dp(a, 12);
        top.addView(titles, tlp);

        ImageView more = Ui.iconButton(a, t, R.drawable.ic_more, a.getString(R.string.vm_more),
                () -> showMore(a, vm));
        top.addView(more);
        card.addView(top);

        LinearLayout bottom = Ui.row(a);
        LinearLayout.LayoutParams blp = Ui.lp(Ui.MATCH, Ui.WRAP);
        blp.topMargin = Ui.dp(a, 14);
        card.addView(bottom, blp);

        boolean running = RuntimeState.isRunning(vm.id);
        String status;
        int fg;
        int bg;
        if (running) {
            status = a.getString(R.string.vm_status_running);
            fg = t.success;
            bg = t.successSoft;
        } else if (!engine.available) {
            status = a.getString(R.string.vm_status_engine_missing);
            fg = t.warning;
            bg = t.warningSoft;
        } else if (vm.lastExitCode != 0) {
            status = a.getString(R.string.vm_status_error);
            fg = t.danger;
            bg = t.dangerSoft;
        } else {
            status = a.getString(R.string.vm_status_stopped);
            fg = t.text2;
            bg = t.surfaceAlt;
        }
        bottom.addView(Ui.chip(a, status, fg, bg));

        TextView lastRun = Ui.text(a, vm.lastStartedAt == 0
                        ? a.getString(R.string.vm_never_run)
                        : Format.date(vm.lastStartedAt),
                11, t.text3, false);
        LinearLayout.LayoutParams llp = Ui.lp(0, Ui.WRAP, 1);
        llp.leftMargin = Ui.dp(a, 10);
        bottom.addView(lastRun, llp);

        TextView start = Ui.button(a, t, running ? a.getString(R.string.vm_stop)
                : a.getString(R.string.vm_start), true, () -> a.startVm(vm));
        bottom.addView(start);
        return card;
    }

    private static void showMore(MainActivity a, Vm vm) {
        Ui.sheet(a, a.theme, vm.name)
                .addAction(a.getString(R.string.vm_action_start), R.drawable.ic_play, false,
                        () -> a.startVm(vm))
                .addAction(a.getString(R.string.vm_action_edit), R.drawable.ic_edit, false,
                        () -> a.openVm(vm));
    }
}
