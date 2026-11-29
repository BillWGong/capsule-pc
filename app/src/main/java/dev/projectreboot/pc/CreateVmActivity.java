package dev.projectreboot.pc;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;

import dev.projectreboot.pc.data.SystemCatalog;
import dev.projectreboot.pc.data.Vm;
import dev.projectreboot.pc.data.VmStore;
import dev.projectreboot.pc.engine.EngineManager;
import dev.projectreboot.pc.smart.HostProfile;
import dev.projectreboot.pc.smart.Recommendation;
import dev.projectreboot.pc.smart.SmvRules;
import dev.projectreboot.pc.smart.SmartVm;
import dev.projectreboot.pc.ui.Theme;
import dev.projectreboot.pc.ui.Ui;
import dev.projectreboot.pc.util.Format;
import dev.projectreboot.pc.util.ImageImporter;

public class CreateVmActivity extends BaseActivity {

    public static final String EXTRA_OS = "os";
    public static final String EXTRA_PICK_IMAGE = "pick_image";
    public static final String EXTRA_VM_ID = "vm_id";

    private static final int REQ_IMAGE = 41;

    private int step = 0;
    private String osId = "xp";
    private String name;
    private int cores;
    private int ramMb;
    private int diskGb;
    private String cpuModel;
    private String guestArch;
    private String bootOrder = "cdrom";
    private boolean useImage = true;
    private boolean advancedOpen;

    private File pendingImage;
    private String pendingName;
    private String pendingFormat;
    private String pendingSha;
    private long pendingSize;
    private boolean newImport;
    private boolean saved;

    private Vm editing;
    private VmStore store;
    private HostProfile host;
    private SmvRules.Result rec;

    private LinearLayout contentBox;
    private TextView stepLabel;
    private TextView nextButton;
    private EditText nameInput;
    private Ui.DialogSheet importSheet;
    private ProgressBar importBar;
    private TextView importStatus;
    private boolean importCancelled;
    private boolean destroyed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new VmStore(this);
        host = SmartVm.host(this);

        String editId = getIntent().getStringExtra(EXTRA_VM_ID);
        if (editId != null) {
            editing = store.find(editId);
        }
        if (editing != null) {
            osId = editing.osId;
            name = editing.name;
            cores = editing.cores;
            ramMb = editing.ramMb;
            diskGb = editing.diskGb;
            cpuModel = editing.cpuModel;
            guestArch = editing.guestArch;
            bootOrder = editing.bootOrder;
            useImage = editing.imageFile != null && !editing.imageFile.isEmpty();
            File f = store.imageFile(editing);
            if (f != null && f.exists()) {
                pendingImage = f;
                pendingName = editing.imageName;
                pendingFormat = editing.imageFormat;
                pendingSha = editing.imageSha256;
                pendingSize = editing.imageSize;
            }
            step = 2;
        } else {
            String os = getIntent().getStringExtra(EXTRA_OS);
            if (os != null) osId = os;
        }
        rec = SmartVm.recommend(this, osId);
        if (editing == null) resetToRecommendation();

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(theme.bg);

        LinearLayout header = Ui.row(this);
        Ui.pad(header, 14, 10, 14, 8);
        ImageView back = Ui.iconButton(this, theme, R.drawable.ic_back,
                getString(R.string.common_back), this::goBack);
        header.addView(back);
        LinearLayout titles = Ui.column(this);
        TextView title = Ui.text(this, getString(R.string.create_title), 18, theme.text, true);
        stepLabel = Ui.text(this, "", 11.5f, theme.text3, false);
        titles.addView(title);
        titles.addView(stepLabel);
        LinearLayout.LayoutParams tlp = Ui.lp(0, Ui.WRAP, 1);
        tlp.leftMargin = Ui.dp(this, 8);
        header.addView(titles, tlp);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        contentBox = Ui.column(this);
        Ui.pad(contentBox, Ui.contentPad(this), 8, Ui.contentPad(this), 28);
        scroll.addView(contentBox, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(scroll, Ui.lp(Ui.MATCH, 0, 1));

        LinearLayout bottom = Ui.column(this);
        bottom.setBackgroundColor(theme.surface);
        bottom.addView(Ui.divider(this, theme));
        LinearLayout bar = Ui.row(this);
        Ui.pad(bar, 20, 12, 20, 12);
        TextView backBtn = Ui.textButton(this, theme, step == 0
                ? getString(R.string.common_cancel) : getString(R.string.common_back), false, this::goBack);
        bar.addView(backBtn);
        bar.addView(new View(this), Ui.lp(0, 1, 1));
        nextButton = Ui.button(this, theme, nextLabel(), true, this::onNext);
        bar.addView(nextButton);
        bottom.addView(bar);
        root.addView(bottom, Ui.lp(Ui.MATCH, Ui.WRAP));

        setContentView(root);
        applyInsets(root);
        render();

        if (getIntent().getBooleanExtra(EXTRA_PICK_IMAGE, false) && editing == null) {
            root.postDelayed(() -> {
                if (destroyed) return;
                step = 1;
                render();
                pickImage();
            }, 250);
        }
    }

    private void resetToRecommendation() {
        cores = rec.cores;
        ramMb = rec.ramMb;
        diskGb = rec.diskGb;
        cpuModel = rec.cpuModel;
        guestArch = rec.arch;
        bootOrder = useImage ? "cdrom" : "disk";
    }

    private String nextLabel() {
        if (step < 2) return getString(R.string.common_continue);
        return editing == null ? getString(R.string.create_finish) : getString(R.string.common_save);
    }

    private void render() {
        contentBox.removeAllViews();
        stepLabel.setText(getString(R.string.create_step_format, step + 1, stepTitle()));
        if (nextButton != null) nextButton.setText(nextLabel());
        if (step == 0) buildOsStep();
        else if (step == 1) buildImageStep();
        else buildReviewStep();
    }

    private String stepTitle() {
        if (step == 0) return getString(R.string.create_step_os);
        if (step == 1) return getString(R.string.create_step_image);
        return getString(R.string.create_step_review);
    }

    private void goBack() {
        if (step > 0) {
            readName();
            step--;
            render();
        } else {
            finish();
        }
    }

    private void onNext() {
        if (step < 2) {
            if (step == 1) {
                readName();
                if (name == null || name.trim().isEmpty()) {
                    Ui.toast(this, getString(R.string.create_error_name));
                    return;
                }
                name = name.trim();
            }
            step++;
            render();
        } else {
            createMachine();
        }
    }

    private void readName() {
        if (nameInput != null) {
            name = nameInput.getText().toString();
            if (name.length() > 48) name = name.substring(0, 48);
        }
    }

    // ---- step 1: system ---------------------------------------------------

    private void buildOsStep() {
        TextView desc = Ui.text(this, getString(R.string.create_choose_os_desc), 13, theme.text2, false);
        contentBox.addView(desc);

        for (SystemCatalog.Os os : SystemCatalog.all()) {
            boolean selected = os.id.equals(osId);
            LinearLayout card = Ui.card(this, theme, 16);
            card.setBackground(Ui.rounded(theme.surface, Ui.dp(this, 18),
                    selected ? theme.primary : theme.outline, Ui.dp(this, selected ? 2 : 1)));
            card.setClickable(true);
            card.setOnClickListener(v -> selectOs(os.id));

            LinearLayout top = Ui.row(this);
            FrameLayout badge = new FrameLayout(this);
            badge.setBackground(Ui.rounded(SystemCatalog.badgeColor(os.id), Ui.dp(this, 13), 0, 0));
            TextView letter = Ui.text(this, SystemCatalog.badge(os.id), 14, Color.WHITE, true);
            badge.addView(letter, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.CENTER));
            top.addView(badge, new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46)));

            LinearLayout titles = Ui.column(this);
            TextView nm = Ui.text(this, SystemCatalog.label(os.id), 17, theme.text, true);
            TextView sub = Ui.text(this, getString(R.string.system_spec_format, os.recRamMb, os.recDiskGb),
                    11.5f, theme.text3, false);
            titles.addView(nm);
            titles.addView(sub);
            LinearLayout.LayoutParams tlp = Ui.lp(0, Ui.WRAP, 1);
            tlp.leftMargin = Ui.dp(this, 12);
            top.addView(titles, tlp);

            if (selected) {
                top.addView(Ui.icon(this, R.drawable.ic_check, theme.primary, 22));
            }
            card.addView(top);

            TextView d = Ui.text(this, getString(descRes(os.id)), 12.5f, theme.text2, false);
            LinearLayout.LayoutParams dlp = Ui.lp(Ui.MATCH, Ui.WRAP);
            dlp.topMargin = Ui.dp(this, 10);
            card.addView(d, dlp);

            LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, Ui.WRAP);
            clp.topMargin = Ui.dp(this, 12);
            contentBox.addView(card, clp);
        }
    }

    private void selectOs(String newOs) {
        if (newOs.equals(osId)) return;
        String oldDefault = getString(R.string.create_name_default, SystemCatalog.label(osId));
        boolean defaultName = name == null || name.equals(oldDefault);
        osId = newOs;
        rec = SmartVm.recommend(this, osId);
        resetToRecommendation();
        if (defaultName) name = null;
        render();
    }

    private int descRes(String id) {
        if ("win7".equals(id)) return R.string.system_7_desc;
        if ("win10".equals(id)) return R.string.system_10_desc;
        return R.string.system_xp_desc;
    }

    // ---- step 2: image ----------------------------------------------------

    private void buildImageStep() {
        if (name == null) name = getString(R.string.create_name_default, SystemCatalog.label(osId));

        TextView nameLabel = Ui.text(this, getString(R.string.create_name), 12, theme.text3, true);
        contentBox.addView(nameLabel);
        nameInput = Ui.input(this, theme, getString(R.string.create_name_hint));
        nameInput.setText(name);
        LinearLayout.LayoutParams nlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        nlp.topMargin = Ui.dp(this, 6);
        contentBox.addView(nameInput, nlp);

        TextView label = Ui.text(this, getString(R.string.create_choose_image), 12, theme.text3, true);
        LinearLayout.LayoutParams llp = Ui.lp(Ui.MATCH, Ui.WRAP);
        llp.topMargin = Ui.dp(this, 20);
        contentBox.addView(label, llp);
        TextView desc = Ui.text(this, getString(R.string.create_choose_image_desc), 12.5f, theme.text2, false);
        LinearLayout.LayoutParams dlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        dlp.topMargin = Ui.dp(this, 4);
        contentBox.addView(desc, dlp);

        LinearLayout imageCard = Ui.card(this, theme, 16);
        LinearLayout.LayoutParams iclp = Ui.lp(Ui.MATCH, Ui.WRAP);
        iclp.topMargin = Ui.dp(this, 10);
        contentBox.addView(imageCard, iclp);

        if (useImage && pendingImage != null && pendingImage.exists()) {
            LinearLayout top = Ui.row(this);
            top.addView(Ui.icon(this, R.drawable.ic_disk, theme.primary, 22));
            LinearLayout titles = Ui.column(this);
            TextView fn = Ui.text(this, pendingName == null ? pendingImage.getName() : pendingName,
                    14, theme.text, true);
            TextView meta = Ui.text(this, getString(R.string.create_image_size, Format.bytes(pendingSize))
                    + " · " + getString(R.string.create_image_format, formatLabel(pendingFormat)),
                    11.5f, theme.text3, false);
            titles.addView(fn);
            titles.addView(meta);
            LinearLayout.LayoutParams tlp = Ui.lp(0, Ui.WRAP, 1);
            tlp.leftMargin = Ui.dp(this, 12);
            top.addView(titles, tlp);
            imageCard.addView(top);

            if (pendingSha != null && !pendingSha.isEmpty()) {
                TextView sha = Ui.text(this, getString(R.string.create_image_hash,
                        pendingSha.substring(0, Math.min(16, pendingSha.length())) + "…"),
                        10.5f, theme.text3, false);
                sha.setTypeface(Typeface.MONOSPACE);
                LinearLayout.LayoutParams slp = Ui.lp(Ui.MATCH, Ui.WRAP);
                slp.topMargin = Ui.dp(this, 10);
                imageCard.addView(sha, slp);
            }

            LinearLayout actions = Ui.row(this);
            LinearLayout.LayoutParams alp = Ui.lp(Ui.MATCH, Ui.WRAP);
            alp.topMargin = Ui.dp(this, 12);
            imageCard.addView(actions, alp);
            actions.addView(Ui.button(this, theme, getString(R.string.create_image_replace), false,
                    this::pickImage), Ui.lp(0, Ui.WRAP, 1));
            TextView remove = Ui.textButton(this, theme, getString(R.string.common_remove), true, () -> {
                useImage = false;
                bootOrder = "disk";
                render();
            });
            LinearLayout.LayoutParams rlp = Ui.lp(Ui.WRAP, Ui.WRAP);
            rlp.leftMargin = Ui.dp(this, 6);
            actions.addView(remove, rlp);
        } else {
            imageCard.addView(Ui.text(this, getString(R.string.create_image_none), 14, theme.text, true));
            TextView hint = Ui.text(this, getString(R.string.create_choose_image_desc), 12, theme.text3, false);
            LinearLayout.LayoutParams hlp = Ui.lp(Ui.MATCH, Ui.WRAP);
            hlp.topMargin = Ui.dp(this, 4);
            imageCard.addView(hint, hlp);
            TextView pick = Ui.button(this, theme, getString(R.string.create_image_import), true,
                    this::pickImage);
            LinearLayout.LayoutParams plp = Ui.lp(Ui.MATCH, Ui.WRAP);
            plp.topMargin = Ui.dp(this, 12);
            imageCard.addView(pick, plp);
        }

        LinearLayout blank = Ui.row(this);
        Ui.pad(blank, 14, 13, 14, 13);
        blank.setBackground(Ui.rounded(theme.surface, Ui.dp(this, 14), theme.outline, Ui.dp(this, 1)));
        blank.setClickable(true);
        blank.setOnClickListener(v -> {
            useImage = !useImage;
            if (useImage && pendingImage == null) {
                pickImage();
                return;
            }
            bootOrder = useImage ? "cdrom" : "disk";
            render();
        });
        LinearLayout.LayoutParams blp = Ui.lp(Ui.MATCH, Ui.WRAP);
        blp.topMargin = Ui.dp(this, 12);
        contentBox.addView(blank, blp);
        blank.addView(Ui.icon(this, useImage ? R.drawable.ic_check : R.drawable.ic_info,
                useImage ? theme.success : theme.text3, 19));
        TextView blankText = Ui.text(this, getString(R.string.create_blank_disk), 13, theme.text, false);
        LinearLayout.LayoutParams btlp = Ui.lp(0, Ui.WRAP, 1);
        btlp.leftMargin = Ui.dp(this, 10);
        blank.addView(blankText, btlp);

        if (!useImage) {
            TextView warn = Ui.text(this, getString(R.string.create_blank_disk_warn), 12, theme.warning, false);
            LinearLayout.LayoutParams wlp = Ui.lp(Ui.MATCH, Ui.WRAP);
            wlp.topMargin = Ui.dp(this, 8);
            contentBox.addView(warn, wlp);
        }

        LinearLayout legal = Ui.card(this, theme, 14);
        legal.setBackground(Ui.rounded(theme.surfaceAlt, Ui.dp(this, 14), 0, 0));
        LinearLayout legalTitle = Ui.row(this);
        legalTitle.addView(Ui.icon(this, R.drawable.ic_info, theme.text2, 17));
        TextView lt = Ui.text(this, getString(R.string.system_legal_title), 12, theme.text, true);
        LinearLayout.LayoutParams ltlp = Ui.lp(Ui.WRAP, Ui.WRAP);
        ltlp.leftMargin = Ui.dp(this, 8);
        legalTitle.addView(lt, ltlp);
        legal.addView(legalTitle);
        TextView lb = Ui.text(this, getString(R.string.system_legal_body), 11.5f, theme.text2, false);
        LinearLayout.LayoutParams lblp = Ui.lp(Ui.MATCH, Ui.WRAP);
        lblp.topMargin = Ui.dp(this, 6);
        legal.addView(lb, lblp);
        LinearLayout.LayoutParams legalLp = Ui.lp(Ui.MATCH, Ui.WRAP);
        legalLp.topMargin = Ui.dp(this, 20);
        contentBox.addView(legal, legalLp);
    }

    private String formatLabel(String fmt) {
        if ("iso".equals(fmt)) return getString(R.string.format_iso);
        if ("qcow2".equals(fmt)) return getString(R.string.format_qcow2);
        if ("img".equals(fmt)) return getString(R.string.format_img);
        return getString(R.string.format_unknown);
    }

    private void pickImage() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/octet-stream", "application/x-iso9660-image",
                "application/x-cd-image", "application/x-raw-disk-image", "*/*"});
        try {
            startActivityForResult(i, REQ_IMAGE);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.import_failed));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_IMAGE && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String display = queryName(uri);
            startImport(uri, display);
        }
    }

    private String queryName(Uri uri) {
        String display = "image.img";
        ContentResolver cr = getContentResolver();
        try (Cursor c = cr.query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String v = c.getString(idx);
                    if (v != null && !v.isEmpty()) display = v;
                }
            }
        } catch (Exception ignored) {
        }
        return display;
    }

    private void startImport(Uri uri, String display) {
        importCancelled = false;
        importSheet = Ui.sheet(this, theme, getString(R.string.import_title));
        LinearLayout body = Ui.column(this);
        Ui.pad(body, 22, 4, 22, 12);
        importStatus = Ui.text(this, getString(R.string.import_copying), 13, theme.text2, false);
        body.addView(importStatus);
        importBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        importBar.setMax(1000);
        importBar.setProgress(0);
        if (importBar.getProgressDrawable() != null) {
            importBar.getProgressDrawable().setTint(theme.primary);
        }
        LinearLayout.LayoutParams plp = Ui.lp(Ui.MATCH, Ui.WRAP);
        plp.topMargin = Ui.dp(this, 12);
        body.addView(importBar, plp);
        TextView cancel = Ui.textButton(this, theme, getString(R.string.common_cancel), true, () -> {
            importCancelled = true;
            if (importSheet != null) importSheet.dismiss();
        });
        LinearLayout.LayoutParams clp = Ui.lp(Ui.WRAP, Ui.WRAP);
        clp.topMargin = Ui.dp(this, 10);
        body.addView(cancel, clp);
        importSheet.add(body);

        Handler main = new Handler(Looper.getMainLooper());
        ImageImporter.importImage(this, uri, display, new ImageImporter.Listener() {
            @Override
            public void onProgress(long copied, long total) {
                main.post(() -> {
                    if (importBar == null || destroyed) return;
                    if (total > 0) {
                        importBar.setProgress((int) (copied * 1000 / total));
                        importStatus.setText(getString(R.string.import_progress,
                                Format.bytes(copied), Format.bytes(total)));
                    } else {
                        importStatus.setText(Format.bytes(copied));
                    }
                });
            }

            @Override
            public void onDone(ImageImporter.Result result) {
                main.post(() -> {
                    if (destroyed) {
                        //noinspection ResultOfMethodCallIgnored
                        result.file.delete();
                        return;
                    }
                    if (importSheet != null) importSheet.dismiss();
                    importSheet = null;
                    importBar = null;
                    if (importCancelled) {
                        //noinspection ResultOfMethodCallIgnored
                        result.file.delete();
                        return;
                    }
                    kindImport(result);
                });
            }

            @Override
            public void onError(Exception e) {
                main.post(() -> {
                    if (destroyed) return;
                    if (importSheet != null) importSheet.dismiss();
                    importSheet = null;
                    importBar = null;
                    Ui.toast(CreateVmActivity.this, getString(R.string.import_failed));
                });
            }
        });
    }

    private void kindImport(ImageImporter.Result r) {
        if (newImport && pendingImage != null && pendingImage.exists()) {
            //noinspection ResultOfMethodCallIgnored
            pendingImage.delete();
        }
        pendingImage = r.file;
        pendingName = r.displayName;
        pendingFormat = r.format;
        pendingSha = r.sha256;
        pendingSize = r.size;
        newImport = true;
        useImage = true;
        bootOrder = "cdrom";
        readName();
        render();
        Ui.toast(this, getString(R.string.import_detected, formatLabel(r.format)));
    }

    // ---- step 3: review ---------------------------------------------------

    private void buildReviewStep() {
        TextView desc = Ui.text(this, getString(R.string.create_review_desc), 12.5f, theme.text2, false);
        contentBox.addView(desc);

        LinearLayout summary = Ui.card(this, theme, 18);
        LinearLayout.LayoutParams slp = Ui.lp(Ui.MATCH, Ui.WRAP);
        slp.topMargin = Ui.dp(this, 14);
        contentBox.addView(summary, slp);

        summary.addView(reviewRow(getString(R.string.create_name), name == null ? "—" : name,
                "", false));
        summary.addView(Ui.divider(this, theme));
        summary.addView(reviewRow(getString(R.string.create_system_label), SystemCatalog.label(osId),
                getString(R.string.create_confirm_unverified), false));
        summary.addView(Ui.divider(this, theme));
        summary.addView(reviewRow(getString(R.string.create_cpu), cpuModel,
                getString(R.string.reason_cpu), false));
        summary.addView(Ui.divider(this, theme));
        summary.addView(reviewRow(getString(R.string.field_cores), cores + " " + getString(R.string.unit_cores),
                getString(R.string.reason_cores), false));
        summary.addView(Ui.divider(this, theme));
        summary.addView(reviewRow(getString(R.string.field_ram), ramMb + " MB",
                getString(R.string.reason_ram), false));
        summary.addView(Ui.divider(this, theme));
        summary.addView(reviewRow(getString(R.string.field_disk), diskGb + " GB",
                getString(R.string.reason_disk), false));
        summary.addView(Ui.divider(this, theme));
        summary.addView(reviewRow(getString(R.string.create_display), "VGA std · VNC",
                getString(R.string.reason_display), false));
        summary.addView(Ui.divider(this, theme));
        summary.addView(reviewRow(getString(R.string.create_boot),
                getString("cdrom".equals(bootOrder) ? R.string.create_boot_cdrom : R.string.create_boot_disk),
                getString(R.string.reason_boot), false));
        summary.addView(Ui.divider(this, theme));
        summary.addView(reviewRow(getString(R.string.create_network), getString(R.string.create_network_none),
                getString(R.string.reason_network), false));

        LinearLayout advancedHeader = Ui.row(this);
        Ui.pad(advancedHeader, 18, 14, 18, 14);
        advancedHeader.setClickable(true);
        advancedHeader.setOnClickListener(v -> {
            advancedOpen = !advancedOpen;
            render();
        });
        advancedHeader.addView(Ui.icon(this, R.drawable.ic_tune, theme.text2, 19));
        TextView advTitle = Ui.text(this, getString(R.string.create_advanced), 13.5f, theme.text, true);
        LinearLayout.LayoutParams atlp = Ui.lp(0, Ui.WRAP, 1);
        atlp.leftMargin = Ui.dp(this, 10);
        advancedHeader.addView(advTitle, atlp);
        advancedHeader.addView(Ui.icon(this, advancedOpen ? R.drawable.ic_chevron : R.drawable.ic_chevron,
                theme.text3, 18));
        contentBox.addView(advancedHeader, Ui.lp(Ui.MATCH, Ui.WRAP));

        if (advancedOpen) contentBox.addView(advancedCard());

        EngineManager.Status engine = EngineManager.probe(this);
        LinearLayout warnings = Ui.column(this);
        boolean anyWarning = false;
        for (Recommendation w : rec.warnings) {
            anyWarning = true;
            String msg = w.warningArg > 0 ? getString(res(w.reasonCode), w.warningArg)
                    : getString(res(w.reasonCode));
            warnings.addView(warningRow(msg));
        }
        if (!engine.available) {
            anyWarning = true;
            warnings.addView(warningRow(getString(R.string.warn_engine_missing)));
        }
        if (anyWarning) {
            LinearLayout.LayoutParams wlp = Ui.lp(Ui.MATCH, Ui.WRAP);
            wlp.topMargin = Ui.dp(this, 14);
            contentBox.addView(warnings, wlp);
        }

        LinearLayout unverified = Ui.card(this, theme, 14);
        unverified.setBackground(Ui.rounded(theme.warningSoft, Ui.dp(this, 14), 0, 0));
        LinearLayout ur = Ui.row(this);
        ur.addView(Ui.icon(this, R.drawable.ic_warning, theme.warning, 17));
        TextView ut = Ui.text(this, getString(R.string.create_confirm_unverified), 11.5f, theme.text2, false);
        LinearLayout.LayoutParams utlp = Ui.lp(0, Ui.WRAP, 1);
        utlp.leftMargin = Ui.dp(this, 8);
        ur.addView(ut, utlp);
        unverified.addView(ur);
        LinearLayout.LayoutParams ulp = Ui.lp(Ui.MATCH, Ui.WRAP);
        ulp.topMargin = Ui.dp(this, 14);
        contentBox.addView(unverified, ulp);
    }

    private View reviewRow(String label, String value, String reason, boolean danger) {
        LinearLayout row = Ui.column(this);
        Ui.pad(row, 18, 12, 18, 12);
        LinearLayout top = Ui.row(this);
        TextView l = Ui.text(this, label, 12.5f, theme.text3, false);
        top.addView(l, Ui.lp(0, Ui.WRAP, 1));
        TextView v = Ui.text(this, value, 13.5f, danger ? theme.danger : theme.text, true);
        top.addView(v);
        row.addView(top);
        if (reason != null && !reason.isEmpty()) {
            TextView r = Ui.text(this, reason, 10.5f, theme.text3, false);
            LinearLayout.LayoutParams rlp = Ui.lp(Ui.MATCH, Ui.WRAP);
            rlp.topMargin = Ui.dp(this, 3);
            row.addView(r, rlp);
        }
        return row;
    }

    private View advancedCard() {
        LinearLayout card = Ui.card(this, theme, 16);
        LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP);
        lp.topMargin = Ui.dp(this, 4);
        card.setLayoutParams(lp);

        TextView hint = Ui.text(this, getString(R.string.create_advanced_desc), 11.5f, theme.text2, false);
        card.addView(hint);
        card.addView(Ui.spacer(this, 12));

        // cores stepper
        LinearLayout coresRow = Ui.row(this);
        coresRow.addView(Ui.text(this, getString(R.string.field_cores), 13, theme.text, false),
                Ui.lp(0, Ui.WRAP, 1));
        TextView minus = stepButton("−", () -> {
            cores = Math.max(1, cores - 1);
            render();
        });
        TextView value = Ui.text(this, String.valueOf(cores), 14, theme.text, true);
        value.setGravity(Gravity.CENTER);
        value.setLayoutParams(Ui.lp(Ui.dp(this, 34), Ui.WRAP));
        TextView plus = stepButton("+", () -> {
            cores = Math.min(8, cores + 1);
            render();
        });
        coresRow.addView(minus);
        coresRow.addView(value);
        coresRow.addView(plus);
        card.addView(coresRow);

        card.addView(Ui.spacer(this, 14));
        card.addView(Ui.text(this, getString(R.string.field_ram), 13, theme.text, false));
        card.addView(chipRow(new int[]{256, 512, 1024, 1536, 2048, 3072, 4096}, ramMb,
                v -> ramMb = v, " MB"));

        card.addView(Ui.spacer(this, 14));
        card.addView(Ui.text(this, getString(R.string.field_disk), 13, theme.text, false));
        card.addView(chipRow(new int[]{2, 4, 8, 16, 20, 32, 64}, diskGb,
                v -> diskGb = v, " GB"));

        card.addView(Ui.spacer(this, 14));
        card.addView(Ui.text(this, getString(R.string.create_boot), 13, theme.text, false));
        LinearLayout bootRow = Ui.row(this);
        bootRow.addView(choiceChip(getString(R.string.create_boot_cdrom), "cdrom".equals(bootOrder), () -> {
            bootOrder = "cdrom";
            render();
        }));
        TextView bootDisk = choiceChip(getString(R.string.create_boot_disk), "disk".equals(bootOrder), () -> {
            bootOrder = "disk";
            render();
        });
        LinearLayout.LayoutParams bdlp = Ui.lp(Ui.WRAP, Ui.WRAP);
        bdlp.leftMargin = Ui.dp(this, 8);
        bootRow.addView(bootDisk, bdlp);
        LinearLayout.LayoutParams brlp = Ui.lp(Ui.MATCH, Ui.WRAP);
        brlp.topMargin = Ui.dp(this, 8);
        card.addView(bootRow, brlp);

        TextView reset = Ui.textButton(this, theme, getString(R.string.create_advanced_reset), false, () -> {
            resetToRecommendation();
            render();
        });
        LinearLayout.LayoutParams rlp = Ui.lp(Ui.WRAP, Ui.WRAP);
        rlp.topMargin = Ui.dp(this, 10);
        card.addView(reset, rlp);
        return card;
    }

    private TextView stepButton(String label, Runnable action) {
        TextView b = Ui.text(this, label, 18, theme.text, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.rounded(theme.surfaceAlt, Ui.dp(this, 999), 0, 0));
        b.setLayoutParams(Ui.lp(Ui.dp(this, 34), Ui.dp(this, 34)));
        b.setClickable(true);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private TextView choiceChip(String label, boolean selected, Runnable action) {
        TextView c = Ui.text(this, label, 12, selected ? theme.onPrimarySoft : theme.text2, selected);
        c.setBackground(Ui.rounded(selected ? theme.primarySoft : theme.surfaceAlt, Ui.dp(this, 999),
                selected ? theme.primary : 0, Ui.dp(this, selected ? 1 : 0)));
        Ui.pad(c, 12, 7, 12, 7);
        c.setClickable(true);
        c.setOnClickListener(v -> action.run());
        return c;
    }

    private interface IntSink {
        void accept(int v);
    }

    private View chipRow(int[] values, int current, IntSink sink, String suffix) {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.row(this);
        for (int v : values) {
            TextView chip = choiceChip(v + suffix, v == current, () -> {
                sink.accept(v);
                render();
            });
            LinearLayout.LayoutParams lp = Ui.lp(Ui.WRAP, Ui.WRAP);
            lp.rightMargin = Ui.dp(this, 6);
            row.addView(chip, lp);
        }
        LinearLayout.LayoutParams rowLp = Ui.lp(Ui.MATCH, Ui.WRAP);
        rowLp.topMargin = Ui.dp(this, 8);
        hsv.addView(row, new android.widget.FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
        hsv.setLayoutParams(rowLp);
        return hsv;
    }

    private View warningRow(String msg) {
        LinearLayout row = Ui.row(this);
        Ui.pad(row, 0, 3, 0, 3);
        row.addView(Ui.icon(this, R.drawable.ic_warning, theme.warning, 15));
        TextView t = Ui.text(this, msg, 11.5f, theme.text2, false);
        LinearLayout.LayoutParams lp = Ui.lp(0, Ui.WRAP, 1);
        lp.leftMargin = Ui.dp(this, 8);
        row.addView(t, lp);
        return row;
    }

    private int res(String key) {
        int id = getResources().getIdentifier(key, "string", getPackageName());
        return id == 0 ? R.string.doctor_issue_unknown_cause : id;
    }

    // ---- create -----------------------------------------------------------

    private void createMachine() {
        readName();
        if (name == null || name.trim().isEmpty()) {
            Ui.toast(this, getString(R.string.create_error_name));
            step = 1;
            render();
            return;
        }
        name = name.trim();
        if (name.length() > 48) name = name.substring(0, 48);
        long diskBytes = diskGb * 1024L * 1024L * 1024L;
        long free = SmartVm.freeBytes(this);
        boolean needDisk = editing == null || !store.diskFile(editing).exists();
        if (needDisk && free < 256L * 1024 * 1024) {
            Ui.toast(this, getString(R.string.create_error_space));
            return;
        }
        if (free < diskBytes) {
            Ui.toast(this, getString(R.string.warn_sparse_storage));
        }

        Vm vm = editing == null ? new Vm() : editing.copy();
        vm.name = name;
        vm.osId = osId;
        vm.guestArch = guestArch;
        vm.cpuModel = cpuModel;
        vm.cores = cores;
        vm.ramMb = ramMb;
        vm.diskGb = diskGb;
        vm.bootOrder = bootOrder;
        vm.display = "std";
        vm.network = "none";
        vm.engineId = "qemu";

        try {
            File dir = store.vmDir(vm);
            File disk = new File(dir, vm.diskFile == null ? "disk.raw" : vm.diskFile);
            if (disk.exists() && disk.length() > diskBytes) {
                Ui.toast(this, getString(R.string.create_error_shrink));
                return;
            }
            if (!disk.exists() || disk.length() < diskBytes) {
                try (RandomAccessFile raf = new RandomAccessFile(disk, "rw")) {
                    raf.setLength(diskBytes);
                }
            }

            if (useImage && pendingImage != null && pendingImage.exists()) {
                if (newImport) {
                    String ext = ImageImporter.extensionOf(pendingName);
                    File target = new File(dir, "image." + ext);
                    if (target.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        target.delete();
                    }
                    if (!pendingImage.renameTo(target)) {
                        copyFile(pendingImage, target);
                        //noinspection ResultOfMethodCallIgnored
                        pendingImage.delete();
                    }
                    pendingImage = target;
                    newImport = false;
                    vm.imageFile = target.getName();
                } else if (vm.imageFile == null || vm.imageFile.isEmpty()) {
                    vm.imageFile = pendingImage.getName();
                }
                vm.imageName = pendingName;
                vm.imageFormat = pendingFormat;
                vm.imageSha256 = pendingSha;
                vm.imageSize = pendingSize;
            } else {
                if (editing != null) {
                    File old = store.imageFile(editing);
                    if (old != null && old.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        old.delete();
                    }
                }
                vm.imageFile = "";
                vm.imageName = "";
                vm.imageFormat = "";
                vm.imageSha256 = "";
                vm.imageSize = 0;
            }

            if (editing == null) vm.lastExitCode = 0;
            store.save(vm);
            saved = true;
            setResult(RESULT_OK);
            if (editing == null) {
                Ui.sheet(this, theme, getString(R.string.create_success))
                        .addAction(getString(R.string.vm_action_start), R.drawable.ic_play, false, () -> {
                            Intent i = new Intent(this, RunnerActivity.class);
                            i.putExtra(RunnerActivity.EXTRA_VM_ID, vm.id);
                            startActivity(i);
                            finish();
                        })
                        .addAction(getString(R.string.common_done), R.drawable.ic_check, false,
                                this::finish);
            } else {
                Ui.toast(this, getString(R.string.vm_edit_saved));
                finish();
            }
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.create_error_disk) + " — " + e.getMessage());
        }
    }

    private static void copyFile(File src, File dst) throws Exception {
        try (FileInputStream in = new FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[1024 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        destroyed = true;
        importCancelled = true;
        if (newImport && !saved && pendingImage != null && pendingImage.exists()) {
            //noinspection ResultOfMethodCallIgnored
            pendingImage.delete();
        }
    }

    @Override
    public void onBackPressed() {
        if (step > 0) {
            goBack();
        } else {
            super.onBackPressed();
        }
    }
}
