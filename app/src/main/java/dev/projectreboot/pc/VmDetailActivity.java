package dev.projectreboot.pc;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import dev.projectreboot.pc.data.LogStore;
import dev.projectreboot.pc.data.SystemCatalog;
import dev.projectreboot.pc.data.Vm;
import dev.projectreboot.pc.data.VmStore;
import dev.projectreboot.pc.doctor.Diagnosis;
import dev.projectreboot.pc.doctor.VmDoctor;
import dev.projectreboot.pc.engine.EngineManager;
import dev.projectreboot.pc.passport.Passport;
import dev.projectreboot.pc.ui.Theme;
import dev.projectreboot.pc.ui.Ui;
import dev.projectreboot.pc.util.Format;

public class VmDetailActivity extends BaseActivity {

    public static final String EXTRA_VM_ID = "vm_id";
    private static final int REQ_EXPORT = 71;
    private static final int REQ_EXPORT_LOG = 72;

    private VmStore store;
    private Vm vm;
    private LinearLayout content;
    private String pendingPassport;
    private String pendingLog;
    private boolean resumedOnce;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new VmStore(this);
        String id = getIntent().getStringExtra(EXTRA_VM_ID);
        vm = id == null ? null : store.find(id);
        if (vm == null) {
            finish();
            return;
        }
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!resumedOnce) {
            resumedOnce = true;
            return;
        }
        if (vm != null) {
            Vm fresh = store.find(vm.id);
            if (fresh == null) {
                finish();
                return;
            }
            vm = fresh;
            if (content != null) build();
        }
    }

    private void build() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(theme.bg);

        LinearLayout header = Ui.row(this);
        Ui.pad(header, 14, 10, 14, 8);
        header.addView(Ui.iconButton(this, theme, R.drawable.ic_back,
                getString(R.string.common_back), this::finish));
        LinearLayout titles = Ui.column(this);
        titles.addView(Ui.text(this, vm.name, 18, theme.text, true));
        titles.addView(Ui.text(this, SystemCatalog.label(vm.osId), 11.5f, theme.text3, false));
        LinearLayout.LayoutParams tlp = Ui.lp(0, Ui.WRAP, 1);
        tlp.leftMargin = Ui.dp(this, 8);
        header.addView(titles, tlp);
        header.addView(Ui.iconButton(this, theme, R.drawable.ic_delete,
                getString(R.string.common_delete), this::confirmDelete));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        content = Ui.column(this);
        Ui.pad(content, Ui.contentPad(this), 8, Ui.contentPad(this), 28);
        scroll.addView(content, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(scroll, Ui.lp(Ui.MATCH, 0, 1));
        setContentView(root);
        applyInsets(root);

        EngineManager.Status engine = EngineManager.probe(this);

        LinearLayout hero = Ui.card(this, theme, 18);
        LinearLayout heroTop = Ui.row(this);
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Ui.rounded(SystemCatalog.badgeColor(vm.osId), Ui.dp(this, 15), 0, 0));
        TextView letter = Ui.text(this, SystemCatalog.badge(vm.osId), 15, 0xFFFFFFFF, true);
        badge.addView(letter, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.CENTER));
        heroTop.addView(badge, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        LinearLayout heroTitles = Ui.column(this);
        heroTitles.addView(Ui.text(this, vm.name, 18, theme.text, true));
        heroTitles.addView(Ui.text(this, getString(R.string.vm_spec_format, vm.cores, vm.ramMb, vm.diskGb),
                12, theme.text2, false));
        LinearLayout.LayoutParams htlp = Ui.lp(0, Ui.WRAP, 1);
        htlp.leftMargin = Ui.dp(this, 12);
        heroTop.addView(heroTitles, htlp);
        String status = engine.available
                ? (vm.lastExitCode != 0 ? getString(R.string.vm_status_error) : getString(R.string.vm_status_stopped))
                : getString(R.string.vm_status_engine_missing);
        int fg = !engine.available ? theme.warning : (vm.lastExitCode != 0 ? theme.danger : theme.text2);
        int bg = !engine.available ? theme.warningSoft : (vm.lastExitCode != 0 ? theme.dangerSoft : theme.surfaceAlt);
        heroTop.addView(Ui.chip(this, status, fg, bg));
        hero.addView(heroTop);

        if (!vm.verified) {
            LinearLayout note = Ui.row(this);
            LinearLayout.LayoutParams nlp = Ui.lp(Ui.MATCH, Ui.WRAP);
            nlp.topMargin = Ui.dp(this, 10);
            hero.addView(note, nlp);
            note.addView(Ui.icon(this, R.drawable.ic_warning, theme.warning, 14));
            TextView nt = Ui.text(this, getString(R.string.create_confirm_unverified), 10.5f,
                    theme.text3, false);
            LinearLayout.LayoutParams ntlp = Ui.lp(0, Ui.WRAP, 1);
            ntlp.leftMargin = Ui.dp(this, 6);
            note.addView(nt, ntlp);
        }

        LinearLayout actions = Ui.row(this);
        LinearLayout.LayoutParams alp = Ui.lp(Ui.MATCH, Ui.WRAP);
        alp.topMargin = Ui.dp(this, 14);
        hero.addView(actions, alp);
        actions.addView(Ui.button(this, theme, getString(R.string.vm_action_start), true,
                this::start), Ui.lp(0, Ui.WRAP, 1));
        TextView edit = Ui.button(this, theme, getString(R.string.vm_action_edit), false, () -> {
            Intent i = new Intent(this, CreateVmActivity.class);
            i.putExtra(CreateVmActivity.EXTRA_VM_ID, vm.id);
            startActivity(i);
        });
        LinearLayout.LayoutParams elp = Ui.lp(0, Ui.WRAP, 1);
        elp.leftMargin = Ui.dp(this, 8);
        actions.addView(edit, elp);
        content.addView(hero);

        TextView infoTitle = Ui.text(this, getString(R.string.common_details), 12, theme.text3, true);
        infoTitle.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams itlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        itlp.topMargin = Ui.dp(this, 24);
        itlp.bottomMargin = Ui.dp(this, 8);
        content.addView(infoTitle, itlp);

        LinearLayout info = Ui.card(this, theme, 0);
        File img = store.imageFile(vm);
        addInfo(info, getString(R.string.vm_detail_image),
                img == null || !img.exists() ? getString(R.string.vm_detail_none)
                        : (vm.imageName == null || vm.imageName.isEmpty() ? img.getName() : vm.imageName));
        if (img != null && img.exists()) {
            addInfo(info, getString(R.string.create_image_format), formatLabel(vm.imageFormat));
            addInfo(info, getString(R.string.create_image_size), Format.bytes(img.length()));
            if (vm.imageSha256 != null && !vm.imageSha256.isEmpty()) {
                addInfo(info, "SHA-256", vm.imageSha256.substring(0,
                        Math.min(24, vm.imageSha256.length())) + "…");
            }
        }
        File disk = store.diskFile(vm);
        addInfo(info, getString(R.string.vm_detail_disk),
                vm.diskGb + " GB · " + (disk.exists() ? Format.bytes(disk.length()) : "—"));
        addInfo(info, getString(R.string.create_cpu), vm.cpuModel);
        addInfo(info, getString(R.string.create_display), "VGA std · VNC (local)");
        addInfo(info, getString(R.string.create_network), getString(R.string.create_network_none));
        addInfo(info, getString(R.string.vm_detail_engine), "QEMU · TCG · " + (engine.available
                ? getString(R.string.settings_engine_value_ready) : getString(R.string.settings_engine_value_missing)));
        addInfo(info, getString(R.string.vm_detail_created), Format.date(vm.createdAt));
        content.addView(info);

        TextView toolsTitle = Ui.text(this, getString(R.string.vm_tools), 12, theme.text3, true);
        toolsTitle.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams tt = Ui.lp(Ui.MATCH, Ui.WRAP);
        tt.topMargin = Ui.dp(this, 24);
        tt.bottomMargin = Ui.dp(this, 8);
        content.addView(toolsTitle, tt);

        LinearLayout tools = Ui.card(this, theme, 0);
        tools.addView(toolRow(R.drawable.ic_log, getString(R.string.vm_action_logs), this::showLogs));
        tools.addView(Ui.divider(this, theme));
        tools.addView(toolRow(R.drawable.ic_warning, getString(R.string.vm_action_doctor), this::showDoctor));
        tools.addView(Ui.divider(this, theme));
        tools.addView(toolRow(R.drawable.ic_export, getString(R.string.vm_action_export), this::exportPassport));
        tools.addView(Ui.divider(this, theme));
        tools.addView(toolRow(R.drawable.ic_delete, getString(R.string.vm_action_delete), this::confirmDelete, true));
        content.addView(tools);
    }

    private void addInfo(LinearLayout parent, String label, String value) {
        LinearLayout row = Ui.row(this);
        Ui.pad(row, 18, 12, 18, 12);
        TextView l = Ui.text(this, label, 12, theme.text3, false);
        row.addView(l, Ui.lp(0, Ui.WRAP, 1));
        TextView v = Ui.text(this, value, 12.5f, theme.text, false);
        v.setGravity(Gravity.END);
        v.setTextIsSelectable(true);
        row.addView(v);
        parent.addView(row);
        parent.addView(Ui.divider(this, theme));
    }

    private View toolRow(int icon, String label, Runnable action) {
        return toolRow(icon, label, action, false);
    }

    private View toolRow(int icon, String label, Runnable action, boolean danger) {
        LinearLayout row = Ui.row(this);
        Ui.pad(row, 16, 15, 16, 15);
        row.setClickable(true);
        row.setOnClickListener(v -> action.run());
        row.addView(Ui.icon(this, icon, danger ? theme.danger : theme.text2, 19));
        TextView tv = Ui.text(this, label, 14, danger ? theme.danger : theme.text, false);
        LinearLayout.LayoutParams lp = Ui.lp(0, Ui.WRAP, 1);
        lp.leftMargin = Ui.dp(this, 12);
        row.addView(tv, lp);
        row.addView(Ui.icon(this, R.drawable.ic_chevron, theme.text3, 17));
        return row;
    }

    private String formatLabel(String fmt) {
        if ("iso".equals(fmt)) return getString(R.string.format_iso);
        if ("qcow2".equals(fmt)) return getString(R.string.format_qcow2);
        if ("img".equals(fmt)) return getString(R.string.format_img);
        return getString(R.string.format_unknown);
    }

    private void start() {
        Intent i = new Intent(this, RunnerActivity.class);
        i.putExtra(RunnerActivity.EXTRA_VM_ID, vm.id);
        startActivity(i);
    }

    private void showLogs() {
        Theme t = theme;
        Ui.DialogSheet s = Ui.sheet(this, t, getString(R.string.logs_title));
        LinearLayout body = Ui.column(this);
        Ui.pad(body, 22, 4, 22, 12);
        String log = LogStore.tail(store.logFile(vm), 400);
        final String logText = log.isEmpty() ? getString(R.string.logs_empty) : log;
        TextView tv = Ui.text(this, logText, 10, t.text2, false);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        tv.setBackground(Ui.rounded(t.surfaceAlt, Ui.dp(this, 10), 0, 0));
        tv.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        ScrollView sv = new ScrollView(this);
        sv.addView(tv, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        body.addView(sv, Ui.lp(Ui.MATCH, Ui.dp(this, 280)));
        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams rlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        rlp.topMargin = Ui.dp(this, 10);
        body.addView(row, rlp);
        row.addView(Ui.button(this, t, getString(R.string.vm_action_doctor), false, () -> {
            s.dismiss();
            showDoctor();
        }), Ui.lp(0, Ui.WRAP, 1));
        TextView export = Ui.button(this, t, getString(R.string.logs_export), false,
                () -> exportLog(logText));
        LinearLayout.LayoutParams elp = Ui.lp(0, Ui.WRAP, 1);
        elp.leftMargin = Ui.dp(this, 8);
        row.addView(export, elp);
        s.add(body);
    }

    private void exportLog(String log) {
        try {
            pendingLog = log;
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");
            String safe = vm.name.replaceAll("[^A-Za-z0-9\\u4e00-\\u9fa5_-]", "_");
            i.putExtra(Intent.EXTRA_TITLE, "capsule-log-" + safe + ".txt");
            startActivityForResult(i, REQ_EXPORT_LOG);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.passport_export_failed));
        }
    }

    private void showDoctor() {
        String log = LogStore.read(store.logFile(vm));
        int session = log.lastIndexOf("--- session start ---");
        if (session > 0) log = log.substring(session);
        boolean engineMissing = !EngineManager.probe(this).available;
        File img = store.imageFile(vm);
        boolean imageExists = img == null || img.exists();
        java.util.List<Diagnosis> list = VmDoctor.diagnose(log, engineMissing, imageExists, vm.lastExitCode);
        Theme t = theme;
        Ui.DialogSheet s = Ui.sheet(this, t, getString(R.string.doctor_title));
        LinearLayout body = Ui.column(this);
        Ui.pad(body, 22, 4, 22, 12);
        body.addView(Ui.text(this, getString(R.string.doctor_desc), 12, t.text2, false));
        if (list.isEmpty()) {
            body.addView(Ui.text(this, getString(R.string.doctor_no_issue), 14, t.success, true),
                    Ui.withTop(this, null, 12));
            body.addView(Ui.text(this, getString(R.string.doctor_no_issue_desc), 11.5f, t.text2, false),
                    Ui.withTop(this, null, 4));
        } else {
            for (Diagnosis d : list) {
                LinearLayout card = Ui.card(this, t, 12);
                card.setBackground(Ui.rounded(t.surfaceAlt, Ui.dp(this, 12), 0, 0));
                LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, Ui.WRAP);
                clp.topMargin = Ui.dp(this, 8);
                body.addView(card, clp);
                card.addView(Ui.text(this, getString(diagRes(d.code, "title")), 12, t.text, true));
                card.addView(Ui.text(this, getString(R.string.doctor_cause) + ": "
                                + getString(diagRes(d.code, "cause")), 11, t.text2, false),
                        Ui.withTop(this, null, 4));
                card.addView(Ui.text(this, getString(R.string.doctor_suggestion) + ": "
                                + getString(diagRes(d.code, "fix")), 11, t.text2, false),
                        Ui.withTop(this, null, 3));
                if (!d.evidence.isEmpty()) {
                    TextView ev = Ui.text(this, d.evidence, 10, t.text3, false);
                    ev.setTypeface(Typeface.MONOSPACE);
                    card.addView(ev, Ui.withTop(this, null, 4));
                }
            }
        }
        s.add(body);
    }

    private int diagRes(String code, String suffix) {
        String prefix;
        switch (code) {
            case "image_not_found":
                prefix = "missing_image";
                break;
            case "low_memory":
                prefix = "low_mem";
                break;
            case "boot_device":
                prefix = "boot";
                break;
            case "engine_failed":
                prefix = "engine";
                break;
            case "engine_missing":
                prefix = "engine_missing";
                break;
            case "crashed":
                prefix = "crash";
                break;
            default:
                prefix = code;
        }
        int id = getResources().getIdentifier("doctor_issue_" + prefix + "_" + suffix,
                "string", getPackageName());
        if (id == 0) id = getResources().getIdentifier("doctor_issue_unknown_" + suffix,
                "string", getPackageName());
        return id;
    }

    private void exportPassport() {
        try {
            pendingPassport = Passport.toJson(this, vm);
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            String safe = vm.name.replaceAll("[^A-Za-z0-9\\u4e00-\\u9fa5_-]", "_");
            i.putExtra(Intent.EXTRA_TITLE, "capsule-passport-" + safe + ".json");
            startActivityForResult(i, REQ_EXPORT);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.passport_export_failed));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_EXPORT && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null || pendingPassport == null) return;
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException();
                out.write(pendingPassport.getBytes(StandardCharsets.UTF_8));
                Ui.toast(this, getString(R.string.passport_export_success));
            } catch (Exception e) {
                Ui.toast(this, getString(R.string.passport_export_failed));
            }
        } else if (requestCode == REQ_EXPORT_LOG && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null || pendingLog == null) return;
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException();
                out.write(pendingLog.getBytes(StandardCharsets.UTF_8));
                Ui.toast(this, getString(R.string.logs_exported));
            } catch (Exception e) {
                Ui.toast(this, getString(R.string.passport_export_failed));
            }
        }
    }

    private void confirmDelete() {
        Ui.confirm(this, theme, getString(R.string.vm_delete_title), getString(R.string.vm_delete_body),
                getString(R.string.common_delete), () -> {
                    store.delete(vm.id);
                    finish();
                });
    }
}
