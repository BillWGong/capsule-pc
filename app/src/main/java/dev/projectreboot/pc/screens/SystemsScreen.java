package dev.projectreboot.pc.screens;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.projectreboot.pc.MainActivity;
import dev.projectreboot.pc.R;
import dev.projectreboot.pc.data.SystemCatalog;
import dev.projectreboot.pc.ui.Theme;
import dev.projectreboot.pc.ui.Ui;

public final class SystemsScreen {

    private SystemsScreen() {
    }

    public static View build(MainActivity a) {
        Theme t = a.theme;
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(t.bg);
        Ui.pad(root, Ui.contentPad(a), 14, Ui.contentPad(a), 28);
        scroll.addView(root, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));

        root.addView(Ui.header(a, t, a.getString(R.string.systems_title),
                a.getString(R.string.systems_subtitle)));

        for (SystemCatalog.Os os : SystemCatalog.all()) {
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP);
            lp.topMargin = Ui.dp(a, 16);
            root.addView(osCard(a, t, os), lp);
        }

        LinearLayout legal = Ui.card(a, t, 16);
        legal.setBackground(Ui.rounded(t.surfaceAlt, Ui.dp(a, 18), 0, 0));
        LinearLayout titleRow = Ui.row(a);
        titleRow.addView(Ui.icon(a, R.drawable.ic_info, t.text2, 18));
        TextView legalTitle = Ui.text(a, a.getString(R.string.system_legal_title), 13, t.text, true);
        LinearLayout.LayoutParams ltp = Ui.lp(Ui.WRAP, Ui.WRAP);
        ltp.leftMargin = Ui.dp(a, 8);
        titleRow.addView(legalTitle, ltp);
        legal.addView(titleRow);
        TextView body = Ui.text(a, a.getString(R.string.system_legal_body), 12.5f, t.text2, false);
        LinearLayout.LayoutParams blp = Ui.lp(Ui.MATCH, Ui.WRAP);
        blp.topMargin = Ui.dp(a, 6);
        legal.addView(body, blp);
        LinearLayout.LayoutParams legalLp = Ui.lp(Ui.MATCH, Ui.WRAP);
        legalLp.topMargin = Ui.dp(a, 20);
        root.addView(legal, legalLp);

        LinearLayout links = Ui.card(a, t, 0);
        LinearLayout linksHead = Ui.column(a);
        Ui.pad(linksHead, 18, 16, 18, 8);
        LinearLayout headRow = Ui.row(a);
        headRow.addView(Ui.icon(a, R.drawable.ic_download, t.primary, 18));
        TextView linksTitle = Ui.text(a, a.getString(R.string.system_images_title), 14, t.text, true);
        LinearLayout.LayoutParams htlp = Ui.lp(0, Ui.WRAP, 1);
        htlp.leftMargin = Ui.dp(a, 8);
        headRow.addView(linksTitle, htlp);
        linksHead.addView(headRow);
        TextView linksDesc = Ui.text(a, a.getString(R.string.system_images_desc), 12, t.text2, false);
        LinearLayout.LayoutParams ldlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        ldlp.topMargin = Ui.dp(a, 6);
        linksHead.addView(linksDesc, ldlp);
        links.addView(linksHead);
        links.addView(Ui.divider(a, t));
        addLink(a, links, t, R.string.system_image_freedos, R.string.system_image_freedos_desc,
                "https://www.freedos.org/download/");
        addLink(a, links, t, R.string.system_image_reactos, R.string.system_image_reactos_desc,
                "https://reactos.org/download/");
        addLink(a, links, t, R.string.system_image_windows_eval, R.string.system_image_windows_eval_desc,
                "https://www.microsoft.com/en-us/evalcenter/download-windows-10-enterprise");
        addLink(a, links, t, R.string.system_image_alpine, R.string.system_image_alpine_desc,
                "https://alpinelinux.org/downloads/");
        addLink(a, links, t, R.string.system_image_kolibri, R.string.system_image_kolibri_desc,
                "https://kolibrios.org/en/download");
        TextView legalNote = Ui.text(a, a.getString(R.string.system_image_legal), 11, t.text3, false);
        Ui.pad(legalNote, 18, 10, 18, 16);
        links.addView(legalNote);
        LinearLayout.LayoutParams linkLp = Ui.lp(Ui.MATCH, Ui.WRAP);
        linkLp.topMargin = Ui.dp(a, 16);
        root.addView(links, linkLp);
        return scroll;
    }

    private static void addLink(MainActivity a, LinearLayout parent, Theme t, int titleRes,
                                int descRes, String url) {
        LinearLayout row = Ui.row(a);
        Ui.pad(row, 18, 12, 16, 12);
        row.setClickable(true);
        row.setOnClickListener(v -> {
            try {
                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse(url));
                a.startActivity(i);
            } catch (Exception e) {
                Ui.toast(a, a.getString(R.string.toast_error));
            }
        });
        LinearLayout texts = Ui.column(a);
        texts.addView(Ui.text(a, a.getString(titleRes), 13.5f, t.text, true));
        texts.addView(Ui.text(a, a.getString(descRes), 11, t.text3, false));
        row.addView(texts, Ui.lp(0, Ui.WRAP, 1));
        row.addView(Ui.icon(a, R.drawable.ic_open, t.text3, 17));
        parent.addView(row);
        parent.addView(Ui.divider(a, t));
    }

    private static View osCard(MainActivity a, Theme t, SystemCatalog.Os os) {
        LinearLayout card = Ui.card(a, t, 18);
        LinearLayout top = Ui.row(a);

        android.widget.FrameLayout badge = new android.widget.FrameLayout(a);
        badge.setBackground(Ui.rounded(SystemCatalog.badgeColor(os.id), Ui.dp(a, 14), 0, 0));
        TextView letter = Ui.text(a, SystemCatalog.badge(os.id), 15, 0xFFFFFFFF, true);
        badge.addView(letter, new android.widget.FrameLayout.LayoutParams(
                Ui.WRAP, Ui.WRAP, android.view.Gravity.CENTER));
        top.addView(badge, new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48)));

        TextView name = Ui.text(a, SystemCatalog.label(os.id), 18, t.text, true);
        LinearLayout.LayoutParams nlp = Ui.lp(Ui.WRAP, Ui.WRAP);
        nlp.leftMargin = Ui.dp(a, 12);
        top.addView(name, nlp);

        TextView spacer = new TextView(a);
        top.addView(spacer, Ui.lp(0, 1, 1));
        top.addView(Ui.chip(a, a.getString(R.string.system_unverified), t.warning, t.warningSoft));
        card.addView(top);

        TextView desc = Ui.text(a, a.getString(descRes(os.id)), 13, t.text2, false);
        LinearLayout.LayoutParams dlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        dlp.topMargin = Ui.dp(a, 10);
        card.addView(desc, dlp);

        LinearLayout specs = Ui.row(a);
        LinearLayout.LayoutParams slp = Ui.lp(Ui.MATCH, Ui.WRAP);
        slp.topMargin = Ui.dp(a, 14);
        card.addView(specs, slp);
        specs.addView(specColumn(a, t, a.getString(R.string.system_min),
                a.getString(R.string.system_spec_format, os.minRamMb, os.minDiskGb)), Ui.lp(0, Ui.WRAP, 1));
        specs.addView(specColumn(a, t, a.getString(R.string.system_recommend),
                a.getString(R.string.system_spec_format, os.recRamMb, os.recDiskGb)), Ui.lp(0, Ui.WRAP, 1));

        TextView note = Ui.text(a, a.getString(R.string.system_unverified_desc), 11.5f, t.text3, false);
        LinearLayout.LayoutParams ntlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        ntlp.topMargin = Ui.dp(a, 10);
        card.addView(note, ntlp);

        LinearLayout actions = Ui.row(a);
        LinearLayout.LayoutParams alp = Ui.lp(Ui.MATCH, Ui.WRAP);
        alp.topMargin = Ui.dp(a, 14);
        card.addView(actions, alp);
        actions.addView(Ui.button(a, t, a.getString(R.string.system_create), true,
                () -> a.openCreate(os.id, false)), Ui.lp(0, Ui.WRAP, 1));
        TextView importBtn = Ui.textButton(a, t, a.getString(R.string.system_import), false,
                () -> a.openCreate(os.id, true));
        LinearLayout.LayoutParams ilp = Ui.lp(Ui.WRAP, Ui.WRAP);
        ilp.leftMargin = Ui.dp(a, 6);
        actions.addView(importBtn, ilp);
        return card;
    }

    private static View specColumn(MainActivity a, Theme t, String label, String value) {
        LinearLayout col = Ui.column(a);
        TextView l = Ui.text(a, label, 11, t.text3, false);
        TextView v = Ui.text(a, value, 13, t.text, true);
        LinearLayout.LayoutParams vlp = Ui.lp(Ui.WRAP, Ui.WRAP);
        vlp.topMargin = Ui.dp(a, 2);
        col.addView(l);
        col.addView(v, vlp);
        return col;
    }

    private static int descRes(String id) {
        if ("win7".equals(id)) return R.string.system_7_desc;
        if ("win10".equals(id)) return R.string.system_10_desc;
        return R.string.system_xp_desc;
    }
}
