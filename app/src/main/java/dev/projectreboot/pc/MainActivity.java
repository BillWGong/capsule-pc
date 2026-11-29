package dev.projectreboot.pc;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import dev.projectreboot.pc.data.Vm;
import dev.projectreboot.pc.data.VmStore;
import dev.projectreboot.pc.engine.EngineManager;
import dev.projectreboot.pc.screens.HomeScreen;
import dev.projectreboot.pc.screens.SettingsScreen;
import dev.projectreboot.pc.screens.SystemsScreen;
import dev.projectreboot.pc.ui.Theme;
import dev.projectreboot.pc.ui.Ui;

public class MainActivity extends BaseActivity {

    private FrameLayout content;
    private LinearLayout nav;
    private int tab = 0;
    private View current;

    private static final int TAB_COMPUTERS = 0;
    private static final int TAB_SYSTEMS = 1;
    private static final int TAB_SETTINGS = 2;
    private static final int REQ_IMPORT_PASSPORT = 52;

    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) tab = savedInstanceState.getInt("tab", 0);

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(theme.bg);

        content = new FrameLayout(this);
        root.addView(content, Ui.lp(Ui.MATCH, 0, 1));

        nav = buildNav();
        root.addView(nav, Ui.lp(Ui.MATCH, Ui.WRAP));

        setContentView(root);
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                content.setPadding(0, i.top, 0, 0);
                nav.setPadding(0, 0, 0, i.bottom);
                v.setPadding(i.left, 0, i.right, 0);
                return insets;
            });
            root.requestApplyInsets();
        }
        showTab(tab);
    }

    @Override
    protected void onSaveInstanceState(android.os.Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tab", tab);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tab == TAB_COMPUTERS) showTab(TAB_COMPUTERS);
    }

    private LinearLayout buildNav() {
        LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(theme.surface);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        Ui.pad(bar, 8, 6, 8, 6);
        int[] icons = {R.drawable.ic_computer, R.drawable.ic_store, R.drawable.ic_settings};
        int[] labels = {R.string.nav_computers, R.string.nav_systems, R.string.nav_settings};
        for (int i = 0; i < icons.length; i++) {
            final int index = i;
            LinearLayout item = Ui.column(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
            item.setClickable(true);
            item.setOnClickListener(v -> showTab(index));

            FrameLayout iconWrap = new FrameLayout(this);
            iconWrap.setBackground(Ui.rounded(index == tab ? theme.primarySoft : Color.TRANSPARENT,
                    Ui.dp(this, 999), 0, 0));
            ImageView icon = Ui.icon(this, icons[i], index == tab ? theme.primary : theme.text2, 21);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(
                    Ui.dp(this, 21), Ui.dp(this, 21), Gravity.CENTER);
            FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 30));
            iconWrap.addView(icon, ip);
            item.addView(iconWrap, wp);

            TextView label = Ui.text(this, getString(labels[i]), 11,
                    index == tab ? theme.text : theme.text2, index == tab);
            LinearLayout.LayoutParams lp = Ui.lp(Ui.WRAP, Ui.WRAP);
            lp.topMargin = Ui.dp(this, 2);
            item.addView(label, lp);
            bar.addView(item, Ui.lp(0, Ui.WRAP, 1));
        }
        return bar;
    }

    public void showTab(int index) {
        tab = index;
        content.removeAllViews();
        View v;
        if (index == TAB_SYSTEMS) {
            v = SystemsScreen.build(this);
        } else if (index == TAB_SETTINGS) {
            v = SettingsScreen.build(this);
        } else {
            v = HomeScreen.build(this);
        }
        current = v;
        content.addView(v, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        rebuildNav();
    }

    private void rebuildNav() {
        View parent = (View) nav.getParent();
        if (parent instanceof LinearLayout) {
            LinearLayout root = (LinearLayout) parent;
            int idx = root.indexOfChild(nav);
            root.removeView(nav);
            nav = buildNav();
            root.addView(nav, idx, Ui.lp(Ui.MATCH, Ui.WRAP));
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsets insets = root.getRootWindowInsets();
                if (insets != null) {
                    Insets i = insets.getInsets(WindowInsets.Type.systemBars());
                    nav.setPadding(0, 0, 0, i.bottom);
                }
            }
        }
    }

    public void openCreate(String osId, boolean pickImage) {
        android.content.Intent i = new android.content.Intent(this, CreateVmActivity.class);
        if (osId != null) i.putExtra(CreateVmActivity.EXTRA_OS, osId);
        i.putExtra(CreateVmActivity.EXTRA_PICK_IMAGE, pickImage);
        startActivity(i);
    }

    public void openSystems() {
        showTab(TAB_SYSTEMS);
    }

    public void openSettings() {
        showTab(TAB_SETTINGS);
    }

    public void importPassport() {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        try {
            startActivityForResult(i, REQ_IMPORT_PASSPORT);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.passport_import_failed));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_IMPORT_PASSPORT || resultCode != RESULT_OK || data == null
                || data.getData() == null) return;
        try (java.io.InputStream in = getContentResolver().openInputStream(data.getData())) {
            if (in == null) throw new IllegalStateException();
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            Vm imported = dev.projectreboot.pc.passport.Passport.fromJson(
                    bos.toString("UTF-8"));
            if (imported == null) {
                Ui.toast(this, getString(R.string.passport_import_failed));
                return;
            }
            long need = imported.diskGb * 1024L * 1024L * 1024L + 256L * 1024 * 1024;
            if (dev.projectreboot.pc.smart.SmartVm.freeBytes(this) < need) {
                Ui.toast(this, getString(R.string.create_error_space));
                return;
            }
            imported.name = getString(R.string.passport_imported_name, imported.name);
            VmStore store = new VmStore(this);
            java.io.File disk = store.diskFile(imported);
            try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(disk, "rw")) {
                raf.setLength(imported.diskGb * 1024L * 1024L * 1024L);
            }
            store.save(imported);
            Ui.toast(this, getString(R.string.passport_import_success));
            showTab(TAB_COMPUTERS);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.passport_import_failed));
        }
    }

    public void openVm(Vm vm) {
        android.content.Intent i = new android.content.Intent(this, VmDetailActivity.class);
        i.putExtra(VmDetailActivity.EXTRA_VM_ID, vm.id);
        startActivity(i);
    }

    public void startVm(Vm vm) {
        String running = dev.projectreboot.pc.engine.RuntimeState.runningId();
        if (running != null && !running.equals(vm.id)) {
            Ui.toast(this, getString(R.string.runner_busy));
            return;
        }
        android.content.Intent i = new android.content.Intent(this, RunnerActivity.class);
        i.putExtra(RunnerActivity.EXTRA_VM_ID, vm.id);
        startActivity(i);
    }

    public List<Vm> machines() {
        return new VmStore(this).list();
    }

    public EngineManager.Status engineStatus() {
        return EngineManager.probe(this);
    }

    @Override
    public void onBackPressed() {
        if (tab != TAB_COMPUTERS) {
            showTab(TAB_COMPUTERS);
        } else {
            super.onBackPressed();
        }
    }
}
