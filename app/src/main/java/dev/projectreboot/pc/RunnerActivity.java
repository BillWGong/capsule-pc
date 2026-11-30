package dev.projectreboot.pc;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import dev.projectreboot.pc.data.LogStore;
import dev.projectreboot.pc.data.Vm;
import dev.projectreboot.pc.data.VmStore;
import dev.projectreboot.pc.doctor.Diagnosis;
import dev.projectreboot.pc.doctor.VmDoctor;
import dev.projectreboot.pc.engine.EngineManager;
import dev.projectreboot.pc.engine.QemuCommand;
import dev.projectreboot.pc.engine.QemuSpec;
import dev.projectreboot.pc.engine.QmpClient;
import dev.projectreboot.pc.engine.RuntimeState;
import dev.projectreboot.pc.engine.VncClient;
import dev.projectreboot.pc.engine.VncView;
import dev.projectreboot.pc.ui.Theme;
import dev.projectreboot.pc.ui.Ui;
import dev.projectreboot.pc.util.Format;

public class RunnerActivity extends BaseActivity {

    public static final String EXTRA_VM_ID = "vm_id";

    private static final int STATUS_PREPARING = 0;
    private static final int STATUS_RUNNING = 1;
    private static final int STATUS_STOPPED = 2;
    private static final int STATUS_FAILED = 3;
    private static final int STATUS_ENGINE_MISSING = 4;

    private Vm vm;
    private VmStore store;
    private EngineManager.Status engine;
    private File logFile;

    private FrameLayout displayBox;
    private VncView display;
    private LinearLayout overlay;
    private LinearLayout consolePanel;
    private ScrollView consoleScroll;
    private TextView consoleText;
    private LinearLayout inputBar;
    private TextView statusChip;
    private TextView statusLine;
    private TextView modeTrackpad;
    private TextView modeDirect;

    private Process process;
    private QmpClient qmp;
    private VncClient vnc;
    private Thread monitor;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean stopping;
    private boolean consoleVisible;
    private boolean uiHidden;
    private int status = STATUS_PREPARING;
    private int displayW;
    private int displayH;
    private long startedAt;
    private Runnable consoleTicker;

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
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFF000000));
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        logFile = store.logFile(vm);
        buildUi();
        consoleTicker = new Runnable() {
            @Override
            public void run() {
                if (startedAt > 0 && (status == STATUS_PREPARING || status == STATUS_RUNNING)) {
                    updateElapsed();
                }
                if (consoleVisible) refreshConsole();
                main.postDelayed(this, 1000);
            }
        };
        main.postDelayed(consoleTicker, 1000);
        startEngine();
    }

    private void buildUi() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(0xFF000000);

        LinearLayout top = Ui.row(this);
        top.setBackgroundColor(0xFF0A0B0D);
        Ui.pad(top, 10, 8, 10, 8);
        ImageView back = Ui.iconButton(this, Theme.dark(), R.drawable.ic_back,
                getString(R.string.common_back), this::confirmExit);
        top.addView(back);
        LinearLayout titles = Ui.column(this);
        TextView name = Ui.text(this, vm.name, 15, 0xFFF1F3F7, true);
        LinearLayout statusRow = Ui.row(this);
        statusChip = Ui.chip(this, getString(R.string.runner_status_preparing),
                0xFFF2B24C, 0xFF33260F);
        statusLine = Ui.text(this, "", 10.5f, 0xFF9AA1AC, false);
        statusRow.addView(statusChip);
        TextView unverified = Ui.text(this, getString(R.string.runner_unverified),
                10, 0xFF767D88, false);
        LinearLayout.LayoutParams ulp = Ui.lp(Ui.WRAP, Ui.WRAP);
        ulp.leftMargin = Ui.dp(this, 8);
        statusRow.addView(unverified, ulp);
        titles.addView(name);
        LinearLayout.LayoutParams slp = Ui.lp(Ui.WRAP, Ui.WRAP);
        slp.topMargin = Ui.dp(this, 2);
        titles.addView(statusRow, slp);
        top.addView(titles, Ui.lp(0, Ui.WRAP, 1));

        top.addView(Ui.iconButton(this, Theme.dark(), R.drawable.ic_log,
                getString(R.string.runner_console), this::toggleConsole));
        top.addView(Ui.iconButton(this, Theme.dark(), R.drawable.ic_power,
                getString(R.string.runner_power), this::showPowerMenu));
        root.addView(top, Ui.lp(Ui.MATCH, Ui.WRAP));

        displayBox = new FrameLayout(this);
        display = new VncView(this);
        display.setClient(null);
        displayBox.addView(display, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));

        overlay = Ui.column(this);
        overlay.setGravity(Gravity.CENTER);
        overlay.setBackgroundColor(0xE6000000);
        displayBox.addView(overlay, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        root.addView(displayBox, Ui.lp(Ui.MATCH, 0, 1));

        consolePanel = Ui.column(this);
        consolePanel.setBackgroundColor(0xFF0A0B0D);
        consolePanel.setVisibility(View.GONE);
        consoleScroll = new ScrollView(this);
        consoleText = Ui.text(this, "", 10.5f, 0xFFC9D1DC, false);
        consoleText.setTypeface(Typeface.MONOSPACE);
        consoleText.setTextIsSelectable(true);
        Ui.pad(consoleText, 12, 10, 12, 10);
        consoleScroll.addView(consoleText, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        consolePanel.addView(consoleScroll, Ui.lp(Ui.MATCH, Ui.dp(this, 176)));
        root.addView(consolePanel, Ui.lp(Ui.MATCH, Ui.WRAP));

        inputBar = buildInputBar();
        inputBar.setVisibility(View.GONE);
        root.addView(inputBar, Ui.lp(Ui.MATCH, Ui.WRAP));

        setContentView(root);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            top.setPadding(Ui.dp(this, 10) + insets.getSystemWindowInsetLeft(),
                    Ui.dp(this, 8) + insets.getSystemWindowInsetTop(),
                    Ui.dp(this, 10) + insets.getSystemWindowInsetRight(), Ui.dp(this, 8));
            inputBar.setPadding(0, 0, 0, insets.getSystemWindowInsetBottom());
            consolePanel.setPadding(0, 0, 0, insets.getSystemWindowInsetBottom());
            return insets;
        });
        root.requestApplyInsets();
    }

    private LinearLayout buildInputBar() {
        LinearLayout bar = Ui.column(this);
        bar.setBackgroundColor(0xFF111318);
        bar.addView(Ui.divider(this, Theme.dark()));
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.row(this);
        Ui.pad(row, 10, 8, 10, 8);

        modeTrackpad = inputChip(getString(R.string.runner_trackpad), true, () -> {
            display.setMode(VncView.MODE_TRACKPAD);
            updateModeChips();
        });
        modeDirect = inputChip(getString(R.string.runner_direct), false, () -> {
            display.setMode(VncView.MODE_DIRECT);
            updateModeChips();
        });
        row.addView(modeTrackpad, inputLp(0));
        row.addView(modeDirect, inputLp(6));
        row.addView(inputIconChip(R.drawable.ic_keyboard, getString(R.string.runner_keyboard),
                this::showTextInput), inputLp(6));
        row.addView(inputChip(getString(R.string.runner_left_click), false,
                () -> display.click(1)), inputLp(6));
        row.addView(inputChip(getString(R.string.runner_right_click), false,
                () -> display.click(2)), inputLp(6));
        row.addView(inputIconChip(R.drawable.ic_tune, "", this::showInputMenu), inputLp(6));
        hsv.addView(row, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
        bar.addView(hsv, Ui.lp(Ui.MATCH, Ui.WRAP));

        HorizontalScrollView keysScroll = new HorizontalScrollView(this);
        keysScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout keys = Ui.row(this);
        Ui.pad(keys, 10, 0, 10, 8);
        keys.addView(keyCap(getString(R.string.runner_esc), getString(R.string.runner_esc), false,
                () -> tapKey(0xFF1B)), inputLp(0));
        keys.addView(keyCap(getString(R.string.runner_tab), getString(R.string.runner_tab), false,
                () -> tapKey(0xFF09)), inputLp(6));
        keys.addView(keyCap(getString(R.string.runner_enter), getString(R.string.runner_enter), true,
                () -> tapKey(0xFF0D)), inputLp(6));
        keys.addView(keyCap("\u232B", getString(R.string.runner_key_backspace), false,
                () -> tapKey(0xFF08)), inputLp(6));
        keys.addView(keyCap("\u2190", getString(R.string.runner_key_left), false,
                () -> tapKey(0xFF51)), inputLp(6));
        keys.addView(keyCap("\u2191", getString(R.string.runner_key_up), false,
                () -> tapKey(0xFF52)), inputLp(6));
        keys.addView(keyCap("\u2193", getString(R.string.runner_key_down), false,
                () -> tapKey(0xFF54)), inputLp(6));
        keys.addView(keyCap("\u2192", getString(R.string.runner_key_right), false,
                () -> tapKey(0xFF53)), inputLp(6));
        keys.addView(keyCap(getString(R.string.runner_ctrl_alt_del),
                getString(R.string.runner_ctrl_alt_del), false, this::sendCtrlAltDel), inputLp(6));
        keysScroll.addView(keys, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
        bar.addView(keysScroll, Ui.lp(Ui.MATCH, Ui.WRAP));
        return bar;
    }

    private TextView keyCap(String label, String desc, boolean accent, Runnable action) {
        int fg = accent ? 0xFF0A1B3D : 0xFFE3E8F0;
        int bg = accent ? 0xFF7AA2FF : 0xFF20232A;
        TextView t = Ui.text(this, label, 13, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(Ui.dp(this, 46));
        t.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(accent ? 0x550A1B3D : 0x33FFFFFF),
                Ui.rounded(bg, Ui.dp(this, 12), 0, 0), null));
        Ui.pad(t, 14, 11, 14, 11);
        t.setClickable(true);
        t.setContentDescription(desc);
        t.setOnClickListener(v -> action.run());
        return t;
    }

    private LinearLayout.LayoutParams inputLp(int left) {
        LinearLayout.LayoutParams lp = Ui.lp(Ui.WRAP, Ui.WRAP);
        lp.leftMargin = Ui.dp(this, left);
        return lp;
    }

    private TextView inputChip(String label, boolean selected, Runnable action) {
        TextView t = Ui.text(this, label, 12, selected ? 0xFF0A1B3D : 0xFFC9D1DC, selected);
        t.setBackground(Ui.rounded(selected ? 0xFF7AA2FF : 0xFF20232A, Ui.dp(this, 999), 0, 0));
        Ui.pad(t, 14, 8, 14, 8);
        t.setClickable(true);
        t.setOnClickListener(v -> action.run());
        return t;
    }

    private TextView inputIconChip(int iconRes, String label, Runnable action) {
        TextView chip = inputChip(label == null || label.isEmpty() ? " " : label, false, action);
        chip.setCompoundDrawablesWithIntrinsicBounds(iconRes, 0, 0, 0);
        chip.setCompoundDrawablePadding(Ui.dp(this, 6));
        if (chip.getCompoundDrawables()[0] != null) {
            chip.getCompoundDrawables()[0].setTint(0xFFC9D1DC);
        }
        return chip;
    }

    // ---- engine lifecycle -------------------------------------------------

    private void startEngine() {
        stopping = false;
        startedAt = 0;
        displayW = 0;
        displayH = 0;
        engine = EngineManager.probe(this);
        log("capsule: --- session start ---");
        log("capsule: machine=" + vm.name + " os=" + vm.osId + " cpu=" + vm.cpuModel
                + " cores=" + vm.cores + " ram=" + vm.ramMb + "MB disk=" + vm.diskGb + "GB");
        log("capsule: device ABI=" + engine.abi + " android=" + Build.VERSION.RELEASE);
        if (!engine.available) {
            for (String p : engine.checked) log("capsule: engine not found: " + p);
            log("capsule: launch aborted - this APK does not contain an executable QEMU engine");
            setStatus(STATUS_ENGINE_MISSING);
            showMissingPanel();
            consoleVisible = true;
            consolePanel.setVisibility(View.VISIBLE);
            refreshConsole();
            inputBar.setVisibility(View.GONE);
            return;
        }

        File run = new File(getFilesDir(), "run");
        if (!run.exists()) run.mkdirs();
        File vncSock = new File(run, vm.id + ".vnc");
        File qmpSock = new File(run, vm.id + ".qmp");
        //noinspection ResultOfMethodCallIgnored
        vncSock.delete();
        //noinspection ResultOfMethodCallIgnored
        qmpSock.delete();

        QemuSpec spec = new QemuSpec();
        spec.vmName = vm.name;
        spec.cpuModel = vm.cpuModel;
        spec.cores = vm.cores;
        spec.ramMb = vm.ramMb;
        spec.diskPath = store.diskFile(vm).getAbsolutePath();
        File img = store.imageFile(vm);
        spec.imagePath = img != null && img.exists() ? img.getAbsolutePath() : null;
        spec.imageFormat = vm.imageFormat;
        spec.bootOrder = vm.bootOrder;
        spec.vncSocket = vncSock.getAbsolutePath();
        spec.qmpSocket = qmpSock.getAbsolutePath();
        spec.display = "std";
        spec.network = "none";
        File bios = new File(getFilesDir(), "engine");
        if (bios.isDirectory()) spec.biosDir = bios.getAbsolutePath();

        List<String> args = QemuCommand.build(spec);
        List<String> cmd = new ArrayList<>();
        cmd.add(engine.path);
        cmd.addAll(args);
        log("capsule: exec " + quote(engine.path));
        log("capsule: args " + quoteAll(args));

        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(store.vmDir(vm));
            pb.redirectErrorStream(true);
            pb.environment().put("TMPDIR", getCacheDir().getAbsolutePath());
            pb.environment().put("HOME", getFilesDir().getAbsolutePath());
            pb.environment().put("LD_LIBRARY_PATH", getApplicationInfo().nativeLibraryDir
                    + ":" + new File(getFilesDir(), "engine").getAbsolutePath());
            process = pb.start();
            RuntimeState.setRunning(vm.id, true);
            startedAt = System.currentTimeMillis();
            vm.lastStartedAt = startedAt;
            vm.lastExitCode = 0;
            store.save(vm);
            setStatus(STATUS_PREPARING);
            inputBar.setVisibility(View.VISIBLE);
            monitor = new Thread(() -> {
                int code = -1;
                try {
                    code = process.waitFor();
                } catch (Exception ignored) {
                }
                final int exit = code;
                main.post(() -> onProcessExit(exit));
            }, "qemu-monitor");
            monitor.start();
            readOutput(process);
            connectChannels(vncSock, qmpSock);
        } catch (Exception e) {
            log("capsule: process start failed: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            setStatus(STATUS_FAILED);
            inputBar.setVisibility(View.GONE);
            showFailedPanel(e.getMessage());
        }
        refreshConsole();
    }

    private void readOutput(Process p) {
        new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(
                    p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    append(line);
                }
            } catch (Exception ignored) {
            }
        }, "qemu-output").start();
    }

    private void connectChannels(final File vncSock, final File qmpSock) {
        new Thread(() -> {
            long deadline = System.currentTimeMillis() + 15000;
            qmp = new QmpClient();
            while (System.currentTimeMillis() < deadline && process != null && process.isAlive()) {
                if (qmpSock.exists() && qmp.connect(qmpSock.getAbsolutePath())) {
                    log("capsule: QMP connected");
                    break;
                }
                sleep(300);
            }
            boolean connected = false;
            long vncDeadline = System.currentTimeMillis() + 15000;
            while (System.currentTimeMillis() < vncDeadline && process != null && process.isAlive()) {
                if (vncSock.exists()) {
                    try {
                        VncClient c = new VncClient();
                        c.connect(vncSock.getAbsolutePath(), new VncClient.Listener() {
                            @Override
                            public void onFrame(android.graphics.Bitmap b, int w, int h) {
                                display.setFrame(b, w, h);
                            }

                            @Override
                            public void onConnected(int w, int h) {
                                displayW = w;
                                displayH = h;
                                overlay.setVisibility(View.GONE);
                                setStatus(STATUS_RUNNING);
                                log("capsule: display connected " + w + "x" + h);
                            }

                            @Override
                            public void onError(String message) {
                                log("capsule: display error: " + message);
                            }

                            @Override
                            public void onClosed() {
                                log("capsule: display channel closed");
                            }
                        });
                        vnc = c;
                        display.setClient(c);
                        connected = true;
                        break;
                    } catch (IOException e) {
                        log("capsule: display connect retry: " + e.getMessage());
                    }
                }
                sleep(400);
            }
            final boolean ok = connected;
            main.post(() -> {
                if (!ok && status == STATUS_PREPARING) {
                    log("capsule: display channel did not come up, engine may still be booting");
                }
                refreshConsole();
            });
        }, "channel-connect").start();
    }

    private void onProcessExit(int code) {
        boolean wasRunning = status == STATUS_PREPARING || status == STATUS_RUNNING;
        log("capsule: engine exited with code " + code);
        RuntimeState.setRunning(vm.id, false);
        if (vnc != null) vnc.close();
        if (qmp != null) qmp.close();
        display.setClient(null);
        inputBar.setVisibility(View.GONE);
        vm.lastExitCode = code;
        store.save(vm);
        if (stopping) {
            setStatus(STATUS_STOPPED);
        } else if (code == 0) {
            setStatus(STATUS_STOPPED);
        } else {
            setStatus(STATUS_FAILED);
        }
        if (wasRunning) showExitPanel(code);
        refreshConsole();
    }

    private void askStop() {
        if (process == null || !process.isAlive()) {
            finish();
            return;
        }
        Ui.confirm(this, Theme.dark(), getString(R.string.runner_force_off),
                getString(R.string.runner_stop_confirm), getString(R.string.runner_force_off),
                () -> stopEngine(true));
    }

    private void showPowerMenu() {
        if (process == null || !process.isAlive()) {
            finish();
            return;
        }
        Ui.sheet(this, theme, getString(R.string.runner_power_title))
                .addAction(getString(R.string.runner_shutdown), R.drawable.ic_power, false,
                        this::requestShutdown)
                .addAction(getString(R.string.runner_restart), R.drawable.ic_refresh, false,
                        this::requestRestart)
                .addAction(getString(R.string.runner_force_off), R.drawable.ic_stop, true,
                        this::askStop)
                .addAction(getString(R.string.runner_console), R.drawable.ic_log, false,
                        this::toggleConsole);
    }

    private void requestShutdown() {
        if (qmp == null) {
            Ui.toast(this, getString(R.string.runner_no_power_channel));
            return;
        }
        String reply = qmp.execute("system_powerdown");
        log("capsule: QMP system_powerdown -> " + (reply == null ? "no reply" : reply));
        Ui.toast(this, getString(R.string.runner_shutdown_sent));
    }

    private void requestRestart() {
        if (qmp == null) {
            Ui.toast(this, getString(R.string.runner_no_power_channel));
            return;
        }
        String reply = qmp.execute("system_reset");
        log("capsule: QMP system_reset -> " + (reply == null ? "no reply" : reply));
        Ui.toast(this, getString(R.string.runner_restart_sent));
    }

    private void stopEngine(boolean finishAfter) {
        if (stopping) return;
        stopping = true;
        log("capsule: stop requested");
        final Process p = process;
        new Thread(() -> {
            if (qmp != null) qmp.quit();
            sleep(1200);
            if (p != null && p.isAlive()) {
                p.destroy();
                sleep(800);
            }
            if (p != null && p.isAlive()) p.destroyForcibly();
            if (vnc != null) vnc.close();
            if (qmp != null) qmp.close();
            main.post(() -> {
                RuntimeState.setRunning(vm.id, false);
                setStatus(STATUS_STOPPED);
                inputBar.setVisibility(View.GONE);
                if (finishAfter) finish();
            });
        }, "engine-stop").start();
    }

    private void confirmExit() {
        if (process != null && process.isAlive()) {
            Ui.confirm(this, Theme.dark(), getString(R.string.runner_stop),
                    getString(R.string.runner_stop_confirm), getString(R.string.runner_stop),
                    () -> stopEngine(true));
        } else {
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        confirmExit();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (consoleTicker != null) main.removeCallbacks(consoleTicker);
        if (process != null && process.isAlive()) {
            if (qmp != null) qmp.quit();
            process.destroy();
            RuntimeState.setRunning(vm.id, false);
        }
        if (vnc != null) vnc.close();
        if (qmp != null) qmp.close();
    }

    // ---- panels -----------------------------------------------------------

    private void showMissingPanel() {
        overlay.removeAllViews();
        overlay.setVisibility(View.VISIBLE);
        LinearLayout card = Ui.card(this, theme, 20);
        card.setLayoutParams(new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP);
        clp.setMargins(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24));
        card.setLayoutParams(clp);
        card.setGravity(Gravity.CENTER_HORIZONTAL);

        card.addView(Ui.icon(this, R.drawable.ic_warning, theme.warning, 26));
        TextView title = Ui.text(this, getString(R.string.runner_engine_missing_title), 17,
                theme.text, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = Ui.lp(Ui.WRAP, Ui.WRAP);
        tlp.topMargin = Ui.dp(this, 10);
        card.addView(title, tlp);
        TextView desc = Ui.text(this, getString(R.string.runner_engine_missing_desc), 12,
                theme.text2, false);
        desc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        dlp.topMargin = Ui.dp(this, 6);
        card.addView(desc, dlp);

        TextView pathsTitle = Ui.text(this, getString(R.string.runner_engine_paths_title), 11,
                theme.text3, true);
        LinearLayout.LayoutParams ptlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        ptlp.topMargin = Ui.dp(this, 14);
        card.addView(pathsTitle, ptlp);
        StringBuilder sb = new StringBuilder();
        for (String p : engine.checked) sb.append(p.replace("/", "/\u200B")).append('\n');
        TextView paths = Ui.text(this, sb.toString().trim(), 9.5f, theme.text2, false);
        paths.setTypeface(Typeface.MONOSPACE);
        paths.setTextIsSelectable(true);
        paths.setBackground(Ui.rounded(theme.surfaceAlt, Ui.dp(this, 10), 0, 0));
        paths.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        LinearLayout.LayoutParams plp = Ui.lp(Ui.MATCH, Ui.WRAP);
        plp.topMargin = Ui.dp(this, 6);
        card.addView(paths, plp);

        TextView expected = Ui.text(this, getString(R.string.runner_engine_expected), 10.5f,
                theme.text3, false);
        expected.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams elp = Ui.lp(Ui.MATCH, Ui.WRAP);
        elp.topMargin = Ui.dp(this, 10);
        card.addView(expected, elp);

        LinearLayout actions = Ui.row(this);
        LinearLayout.LayoutParams alp = Ui.lp(Ui.MATCH, Ui.WRAP);
        alp.topMargin = Ui.dp(this, 16);
        card.addView(actions, alp);
        actions.addView(Ui.button(this, theme, getString(R.string.runner_console), false,
                this::toggleConsole), Ui.lp(0, Ui.WRAP, 1));
        TextView retry = Ui.button(this, theme, getString(R.string.common_retry), true,
                this::retryEngine);
        LinearLayout.LayoutParams rlp = Ui.lp(0, Ui.WRAP, 1);
        rlp.leftMargin = Ui.dp(this, 8);
        actions.addView(retry, rlp);

        overlay.addView(card);
    }

    private void retryEngine() {
        if (process != null && process.isAlive()) return;
        overlay.removeAllViews();
        overlay.setVisibility(View.GONE);
        consolePanel.setVisibility(consoleVisible ? View.VISIBLE : View.GONE);
        startEngine();
    }

    private void showExitPanel(int code) {
        overlay.removeAllViews();
        overlay.setBackgroundColor(0x99000000);
        overlay.setVisibility(View.VISIBLE);
        LinearLayout card = Ui.card(this, theme, 18);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP);
        clp.setMargins(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24));
        card.setLayoutParams(clp);
        LinearLayout row = Ui.row(this);
        row.addView(Ui.icon(this, code == 0 ? R.drawable.ic_check : R.drawable.ic_error,
                code == 0 ? theme.success : theme.danger, 20));
        TextView t = Ui.text(this, code == 0 ? getString(R.string.runner_status_stopped)
                : getString(R.string.runner_status_failed) + " · "
                + getString(R.string.runner_exit_code, code), 15, theme.text, true);
        LinearLayout.LayoutParams tlp = Ui.lp(0, Ui.WRAP, 1);
        tlp.leftMargin = Ui.dp(this, 10);
        row.addView(t, tlp);
        card.addView(row);
        TextView doctor = Ui.textButton(this, theme, getString(R.string.runner_doctor), false,
                this::showDoctor);
        LinearLayout actions = Ui.row(this);
        LinearLayout.LayoutParams alp = Ui.lp(Ui.MATCH, Ui.WRAP);
        alp.topMargin = Ui.dp(this, 10);
        card.addView(actions, alp);
        actions.addView(Ui.button(this, theme, getString(R.string.runner_start_again), true,
                this::retryEngine), Ui.lp(0, Ui.WRAP, 1));
        LinearLayout.LayoutParams dlp = Ui.lp(Ui.WRAP, Ui.WRAP);
        dlp.leftMargin = Ui.dp(this, 8);
        actions.addView(doctor, dlp);
        overlay.addView(card);
    }

    private void showFailedPanel(String message) {
        overlay.removeAllViews();
        overlay.setVisibility(View.VISIBLE);
        LinearLayout card = Ui.card(this, theme, 20);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP);
        clp.setMargins(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24));
        card.setLayoutParams(clp);
        card.addView(Ui.text(this, getString(R.string.runner_status_failed), 16, theme.danger, true));
        TextView msg = Ui.text(this, message == null ? "" : message, 12, theme.text2, false);
        LinearLayout.LayoutParams mlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        mlp.topMargin = Ui.dp(this, 6);
        card.addView(msg, mlp);
        card.addView(Ui.textButton(this, theme, getString(R.string.runner_console), false,
                this::toggleConsole), Ui.lp(Ui.WRAP, Ui.WRAP));
        overlay.addView(card);
    }

    private void setStatus(int s) {
        status = s;
        int fg;
        int bg;
        String label;
        if (s == STATUS_RUNNING) {
            label = getString(R.string.runner_status_running);
            fg = theme.success;
            bg = theme.successSoft;
        } else if (s == STATUS_STOPPED) {
            label = getString(R.string.runner_status_stopped);
            fg = theme.text2;
            bg = theme.surfaceAlt;
        } else if (s == STATUS_FAILED) {
            label = getString(R.string.runner_status_failed);
            fg = theme.danger;
            bg = theme.dangerSoft;
        } else if (s == STATUS_ENGINE_MISSING) {
            label = getString(R.string.runner_status_engine_missing);
            fg = theme.warning;
            bg = theme.warningSoft;
        } else {
            label = getString(R.string.runner_status_preparing);
            fg = theme.warning;
            bg = theme.warningSoft;
        }
        statusChip.setText(label);
        statusChip.setTextColor(fg);
        statusChip.setBackground(Ui.rounded(bg, Ui.dp(this, 999), 0, 0));
        if (startedAt > 0 && (s == STATUS_RUNNING || s == STATUS_PREPARING)) {
            updateElapsed();
        } else if (s == STATUS_STOPPED || s == STATUS_FAILED) {
            statusChip.setText(label);
        }
    }

    private void updateElapsed() {
        long sec = (System.currentTimeMillis() - startedAt) / 1000;
        statusLine.setText(getString(R.string.runner_elapsed, Format.duration(sec)));
        if (displayW > 0) {
            statusLine.setText(statusLine.getText() + " · "
                    + getString(R.string.runner_display_size, displayW, displayH));
        }
    }

    private void toggleConsole() {
        consoleVisible = !consoleVisible;
        consolePanel.setVisibility(consoleVisible ? View.VISIBLE : View.GONE);
        if (consoleVisible) refreshConsole();
    }

    private void refreshConsole() {
        if (consoleText == null) return;
        String tail = LogStore.tail(logFile, 400);
        if (tail.isEmpty()) tail = getString(R.string.runner_log_empty);
        consoleText.setText(tail);
        consoleScroll.post(() -> consoleScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void showTextInput() {
        Theme t = theme;
        Ui.DialogSheet sheet = Ui.sheet(this, t, getString(R.string.runner_send_text));
        LinearLayout body = Ui.column(this);
        Ui.pad(body, 22, 4, 22, 14);
        EditText input = Ui.input(this, t, getString(R.string.runner_text_hint));
        body.addView(input, Ui.lp(Ui.MATCH, Ui.WRAP));
        TextView send = Ui.button(this, t, getString(R.string.runner_send), true, () -> {
            sendText(input.getText().toString());
            sheet.dismiss();
        });
        LinearLayout.LayoutParams slp = Ui.lp(Ui.MATCH, Ui.WRAP);
        slp.topMargin = Ui.dp(this, 10);
        body.addView(send, slp);
        sheet.add(body);
        input.requestFocus();
        input.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
        }, 200);
    }

    private void sendText(String text) {
        if (vnc == null) return;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            int keysym = ch == '\n' ? 0xFF0D : (ch < 128 ? ch : 0);
            if (keysym == 0) continue;
            vnc.key(true, keysym);
            vnc.key(false, keysym);
        }
    }

    private void showInputMenu() {
        Theme t = theme;
        Ui.sheet(this, t, getString(R.string.create_advanced))
                .addAction(getString(R.string.runner_ctrl_alt_del), R.drawable.ic_keyboard, false,
                        this::sendCtrlAltDel)
                .addAction(getString(R.string.runner_alt_tab), R.drawable.ic_tune, false,
                        this::sendAltTab)
                .addAction(getString(R.string.runner_win), R.drawable.ic_computer, false,
                        () -> tapKey(0xFFEB))
                .addAction(getString(R.string.runner_esc), R.drawable.ic_close, false,
                        () -> tapKey(0xFF1B))
                .addAction(getString(R.string.runner_tab), R.drawable.ic_chevron, false,
                        () -> tapKey(0xFF09))
                .addAction(getString(R.string.runner_enter), R.drawable.ic_play, false,
                        () -> tapKey(0xFF0D))
                .addAction(getString(R.string.runner_doctor), R.drawable.ic_log, false,
                        this::showDoctor)
                .addAction(getString(R.string.runner_console), R.drawable.ic_log, false,
                        this::toggleConsole);
    }

    private void tapKey(int keysym) {
        if (vnc == null) return;
        vnc.key(true, keysym);
        vnc.key(false, keysym);
    }

    private void sendCtrlAltDel() {
        if (vnc == null) return;
        vnc.key(true, 0xFFE3);
        vnc.key(true, 0xFFE9);
        vnc.key(true, 0xFFFF);
        vnc.key(false, 0xFFFF);
        vnc.key(false, 0xFFE9);
        vnc.key(false, 0xFFE3);
    }

    private void sendAltTab() {
        if (vnc == null) return;
        vnc.key(true, 0xFFE9);
        vnc.key(true, 0xFF09);
        vnc.key(false, 0xFF09);
        vnc.key(false, 0xFFE9);
    }

    private void showDoctor() {
        String log = currentSessionLog();
        boolean engineMissing = status == STATUS_ENGINE_MISSING;
        File img = store.imageFile(vm);
        boolean imageExists = img == null || img.exists();
        List<Diagnosis> list = VmDoctor.diagnose(log, engineMissing, imageExists, vm.lastExitCode);
        Theme t = theme;
        Ui.DialogSheet s = Ui.sheet(this, t, getString(R.string.doctor_title));
        LinearLayout body = Ui.column(this);
        Ui.pad(body, 22, 4, 22, 10);
        body.addView(Ui.text(this, getString(R.string.doctor_desc), 12, t.text2, false));
        if (list.isEmpty()) {
            LinearLayout ok = Ui.row(this);
            LinearLayout.LayoutParams olp = Ui.lp(Ui.MATCH, Ui.WRAP);
            olp.topMargin = Ui.dp(this, 14);
            body.addView(ok, olp);
            ok.addView(Ui.icon(this, R.drawable.ic_check, t.success, 18));
            TextView tv = Ui.text(this, getString(R.string.doctor_no_issue), 14, t.text, true);
            LinearLayout.LayoutParams lp = Ui.lp(0, Ui.WRAP, 1);
            lp.leftMargin = Ui.dp(this, 8);
            ok.addView(tv, lp);
            body.addView(Ui.text(this, getString(R.string.doctor_no_issue_desc), 12, t.text2, false),
                    Ui.withTop(this, null, 6));
        } else {
            for (Diagnosis d : list) {
                LinearLayout card = Ui.card(this, t, 14);
                card.setBackground(Ui.rounded(t.surfaceAlt, Ui.dp(this, 14), 0, 0));
                LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, Ui.WRAP);
                clp.topMargin = Ui.dp(this, 10);
                body.addView(card, clp);
                LinearLayout head = Ui.row(this);
                head.addView(Ui.icon(this, R.drawable.ic_warning, t.warning, 17));
                TextView title = Ui.text(this, getString(diagRes(d.code, "title")), 13.5f, t.text, true);
                LinearLayout.LayoutParams hlp = Ui.lp(0, Ui.WRAP, 1);
                hlp.leftMargin = Ui.dp(this, 8);
                head.addView(title, hlp);
                card.addView(head);
                card.addView(Ui.text(this, getString(R.string.doctor_cause) + ": "
                        + getString(diagRes(d.code, "cause")), 11.5f, t.text2, false),
                        Ui.withTop(this, null, 5));
                card.addView(Ui.text(this, getString(R.string.doctor_suggestion) + ": "
                        + getString(diagRes(d.code, "fix")), 11.5f, t.text2, false),
                        Ui.withTop(this, null, 3));
                if (!d.evidence.isEmpty()) {
                    TextView ev = Ui.text(this, d.evidence, 9.5f, t.text3, false);
                    ev.setTypeface(Typeface.MONOSPACE);
                    ev.setTextIsSelectable(true);
                    card.addView(ev, Ui.withTop(this, null, 6));
                }
            }
        }
        TextView copy = Ui.button(this, t, getString(R.string.doctor_copy_all), false, () -> {
            StringBuilder sb = new StringBuilder();
            for (Diagnosis d : list) {
                sb.append(d.code).append(": ").append(d.evidence).append('\n');
            }
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Capsule PC diagnosis", sb.toString()));
                Ui.toast(this, getString(R.string.common_copied));
            }
        });
        LinearLayout.LayoutParams clp = Ui.lp(Ui.WRAP, Ui.WRAP);
        clp.topMargin = Ui.dp(this, 12);
        body.addView(copy, clp);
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

    // ---- console helpers --------------------------------------------------

    private void log(String line) {
        android.util.Log.i("CapsulePC", line);
        LogStore.append(logFile, line);
        if (consoleVisible) main.post(this::refreshConsole);
    }

    private String currentSessionLog() {
        String log = LogStore.read(logFile);
        int i = log.lastIndexOf("--- session start ---");
        return i > 0 ? log.substring(i) : log;
    }

    private void append(String raw) {
        android.util.Log.i("CapsulePC", raw);
        LogStore.append(logFile, raw);
        if (consoleVisible) main.post(this::refreshConsole);
    }

    private void updateModeChips() {        boolean trackpad = display.mode() == VncView.MODE_TRACKPAD;
        modeTrackpad.setTextColor(trackpad ? 0xFF0A1B3D : 0xFFC9D1DC);
        modeTrackpad.setBackground(Ui.rounded(trackpad ? 0xFF7AA2FF : 0xFF20232A,
                Ui.dp(this, 999), 0, 0));
        modeDirect.setTextColor(!trackpad ? 0xFF0A1B3D : 0xFFC9D1DC);
        modeDirect.setBackground(Ui.rounded(!trackpad ? 0xFF7AA2FF : 0xFF20232A,
                Ui.dp(this, 999), 0, 0));
    }

    private static String quote(String s) {
        if (s == null) return "''";
        if (s.indexOf(' ') < 0) return s;
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private static String quoteAll(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) sb.append(quote(s)).append(' ');
        return sb.toString().trim();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }

    // ---- hardware keyboard ------------------------------------------------

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (vnc == null) return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            return super.dispatchKeyEvent(e);
        }
        int sym = keysym(e);
        if (sym == 0) return super.dispatchKeyEvent(e);
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (e.getAction() == KeyEvent.ACTION_MULTIPLE) {
            return true;
        }
        vnc.key(down, sym);
        return true;
    }

    private int keysym(KeyEvent e) {
        int code = e.getKeyCode();
        switch (code) {
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                return 0xFF0D;
            case KeyEvent.KEYCODE_DEL:
                return 0xFF08;
            case KeyEvent.KEYCODE_FORWARD_DEL:
                return 0xFFFF;
            case KeyEvent.KEYCODE_TAB:
                return 0xFF09;
            case KeyEvent.KEYCODE_ESCAPE:
                return 0xFF1B;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return 0xFF51;
            case KeyEvent.KEYCODE_DPAD_UP:
                return 0xFF52;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return 0xFF53;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return 0xFF54;
            case KeyEvent.KEYCODE_MOVE_HOME:
                return 0xFF50;
            case KeyEvent.KEYCODE_MOVE_END:
                return 0xFF57;
            case KeyEvent.KEYCODE_PAGE_UP:
                return 0xFF55;
            case KeyEvent.KEYCODE_PAGE_DOWN:
                return 0xFF56;
            case KeyEvent.KEYCODE_INSERT:
                return 0xFF63;
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_SHIFT_RIGHT:
                return 0xFFE1;
            case KeyEvent.KEYCODE_CTRL_LEFT:
            case KeyEvent.KEYCODE_CTRL_RIGHT:
                return 0xFFE3;
            case KeyEvent.KEYCODE_ALT_LEFT:
            case KeyEvent.KEYCODE_ALT_RIGHT:
                return 0xFFE9;
            case KeyEvent.KEYCODE_META_LEFT:
            case KeyEvent.KEYCODE_META_RIGHT:
                return 0xFFEB;
            case KeyEvent.KEYCODE_CAPS_LOCK:
                return 0xFFE5;
            case KeyEvent.KEYCODE_SPACE:
                return 0x20;
            default:
                break;
        }
        if (code >= KeyEvent.KEYCODE_F1 && code <= KeyEvent.KEYCODE_F12) {
            return 0xFFBE + (code - KeyEvent.KEYCODE_F1);
        }
        int unicode = e.getUnicodeChar();
        if (unicode > 0 && unicode < 128) return unicode;
        return 0;
    }
}
