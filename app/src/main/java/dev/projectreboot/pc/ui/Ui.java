package dev.projectreboot.pc.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.projectreboot.pc.R;

public final class Ui {

    public static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    public static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Keeps cards readable on tablets and foldables while using full width on phones. */
    public static int contentPad(Context c) {
        int w = c.getResources().getConfiguration().screenWidthDp;
        if (w > 600) return Math.max(20, (w - 560) / 2);
        return 20;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean medium) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        t.setLineSpacing(dp(c, 2), 1f);
        return t;
    }

    public static TextView title(Context c, CharSequence s, int color) {
        TextView t = text(c, s, 26, color, true);
        t.setLetterSpacing(-0.02f);
        return t;
    }

    public static TextView section(Context c, CharSequence s, int color) {
        TextView t = text(c, s, 13, color, true);
        t.setLetterSpacing(0.06f);
        t.setAllCaps(true);
        return t;
    }

    public static GradientDrawable rounded(int color, float radius, int strokeColor, float strokeWidth) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        if (strokeWidth > 0 && strokeColor != 0) g.setStroke(Math.max(1, Math.round(strokeWidth)), strokeColor);
        return g;
    }

    public static GradientDrawable topRounded(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
        return g;
    }

    public static void pad(View v, int l, int t, int r, int b) {
        v.setPadding(dp(v.getContext(), l), dp(v.getContext(), t), dp(v.getContext(), r), dp(v.getContext(), b));
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lp(int w, int h, int weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static LinearLayout.LayoutParams margins(LinearLayout.LayoutParams p, Context c,
                                                    int l, int t, int r, int b) {
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    public static View spacer(Context c, int h) {
        View v = new View(c);
        v.setLayoutParams(lp(1, dp(c, h)));
        return v;
    }

    public static View divider(Context c, Theme t) {
        View v = new View(c);
        v.setBackgroundColor(t.outline);
        v.setLayoutParams(lp(MATCH, Math.max(1, dp(c, 1))));
        return v;
    }

    public static LinearLayout card(Context c, Theme t, int padDp) {
        LinearLayout l = column(c);
        l.setBackground(rounded(t.surface, dp(c, 20), t.outline, dp(c, 1)));
        pad(l, padDp, padDp, padDp, padDp);
        return l;
    }

    public static ImageView icon(Context c, int res, int color, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        iv.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp)));
        return iv;
    }

    public static TextView chip(Context c, CharSequence label, int fg, int bg) {
        TextView t = text(c, label, 11.5f, fg, true);
        t.setBackground(rounded(bg, dp(c, 999), 0, 0));
        pad(t, 9, 4, 9, 4);
        return t;
    }

    public static TextView button(Context c, Theme t, CharSequence label, boolean filled, Runnable onClick) {
        int fg = filled ? t.onPrimary : t.onPrimarySoft;
        int bg = filled ? t.primary : t.primarySoft;
        TextView b = text(c, label, 14, fg, true);
        b.setGravity(Gravity.CENTER);
        pad(b, 18, 11, 18, 11);
        GradientDrawable shape = rounded(bg, dp(c, 14), 0, 0);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(withAlpha(fg, 0.14f)), shape, null));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(v -> onClick.run());
        return b;
    }

    public static TextView textButton(Context c, Theme t, CharSequence label, boolean danger, Runnable onClick) {
        int fg = danger ? t.danger : t.primary;
        TextView b = text(c, label, 14, fg, true);
        b.setGravity(Gravity.CENTER);
        pad(b, 12, 9, 12, 9);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(withAlpha(fg, 0.12f)),
                new ColorDrawable(Color.TRANSPARENT), null));
        b.setClickable(true);
        b.setOnClickListener(v -> onClick.run());
        return b;
    }

    public static ImageView iconButton(Context c, Theme t, int res, String desc, Runnable onClick) {
        ImageView b = icon(c, res, t.text2, 22);
        int p = dp(c, 10);
        b.setPadding(p, p, p, p);
        GradientDrawable shape = rounded(0, dp(c, 999), 0, 0);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(withAlpha(t.text, 0.10f)), shape, null));
        b.setContentDescription(desc);
        b.setClickable(true);
        b.setOnClickListener(v -> onClick.run());
        return b;
    }

    public static LinearLayout header(Context c, Theme t, CharSequence title, CharSequence subtitle) {
        LinearLayout col = column(c);
        col.addView(title(c, title, t.text));
        if (subtitle != null && subtitle.length() > 0) {
            TextView sub = text(c, subtitle, 14, t.text2, false);
            LinearLayout.LayoutParams p = lp(MATCH, WRAP);
            p.topMargin = dp(c, 4);
            col.addView(sub, p);
        }
        return col;
    }

    public static LinearLayout.LayoutParams withTop(Context c, View v, int topDp) {
        LinearLayout.LayoutParams p = lp(MATCH, WRAP);
        p.topMargin = dp(c, topDp);
        return p;
    }

    public static void toast(Context c, String msg) {
        android.widget.Toast.makeText(c, msg, android.widget.Toast.LENGTH_SHORT).show();
    }

    public static int withAlpha(int color, float alpha) {
        return Color.argb(Math.round(alpha * 255), Color.red(color), Color.green(color), Color.blue(color));
    }

    public static void hideKeyboard(Activity a) {
        View f = a.getCurrentFocus();
        if (f != null) {
            InputMethodManager imm = (InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(f.getWindowToken(), 0);
        }
    }

    public static EditText input(Context c, Theme t, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setTextColor(t.text);
        e.setHintTextColor(t.text3);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setBackground(rounded(t.surfaceAlt, dp(c, 12), t.outline, dp(c, 1)));
        e.setPadding(dp(c, 14), dp(c, 11), dp(c, 14), dp(c, 11));
        e.setSingleLine(true);
        return e;
    }

    // ---- bottom sheets -------------------------------------------------------

    public static DialogSheet sheet(Activity a, Theme t, String title) {
        DialogSheet s = new DialogSheet(a, t, title);
        return s;
    }

    public static final class DialogSheet {
        public final android.app.Dialog dialog;
        public final LinearLayout content;
        private final Theme theme;
        private final Activity activity;

        DialogSheet(Activity a, Theme t, String title) {
            activity = a;
            theme = t;
            dialog = new android.app.Dialog(a);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout root = column(a);
            root.setBackground(topRounded(t.surface, dp(a, 26)));
            int bottomInset = systemBottomInset(a);
            root.setPadding(0, dp(a, 8), 0, bottomInset + dp(a, 12));

            View handle = new View(a);
            handle.setBackground(rounded(t.outline, dp(a, 999), 0, 0));
            LinearLayout.LayoutParams hp = lp(dp(a, 36), dp(a, 4));
            hp.gravity = Gravity.CENTER_HORIZONTAL;
            hp.topMargin = dp(a, 6);
            root.addView(handle, hp);

            if (title != null && !title.isEmpty()) {
                TextView tv = text(a, title, 18, t.text, true);
                pad(tv, 22, 16, 22, 4);
                root.addView(tv);
            }
            content = column(a);
            root.addView(content, lp(MATCH, WRAP));
            dialog.setContentView(root);
            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                w.setLayout(MATCH, WRAP);
                w.setGravity(Gravity.BOTTOM);
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.setDimAmount(0.45f);
            }
            dialog.show();
            if (w != null) w.setLayout(MATCH, WRAP);
        }

        public DialogSheet add(View v) {
            content.addView(v);
            relayout();
            return this;
        }

        public DialogSheet add(View v, LinearLayout.LayoutParams p) {
            content.addView(v, p);
            relayout();
            return this;
        }

        private void relayout() {
            Window w = dialog.getWindow();
            if (w != null && dialog.isShowing()) w.setLayout(MATCH, WRAP);
        }

        public DialogSheet addAction(String label, int iconRes, boolean danger, Runnable action) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(withAlpha(theme.text, 0.06f)),
                    new ColorDrawable(Color.TRANSPARENT), null));
            pad(row, 22, 14, 22, 14);
            if (iconRes != 0) {
                ImageView ic = icon(activity, iconRes, danger ? theme.danger : theme.text2, 21);
                LinearLayout.LayoutParams ip = lp(dp(activity, 21), dp(activity, 21));
                ip.rightMargin = dp(activity, 14);
                row.addView(ic, ip);
            }
            TextView tv = text(activity, label, 15, danger ? theme.danger : theme.text, false);
            row.addView(tv, lp(0, WRAP, 1));
            row.setClickable(true);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                action.run();
            });
            content.addView(row, lp(MATCH, WRAP));
            relayout();
            return this;
        }

        public void dismiss() {
            dialog.dismiss();
        }
    }

    public static void confirm(Activity a, Theme t, String title, String body,
                               String positive, Runnable onPositive) {
        DialogSheet s = sheet(a, t, null);
        TextView tt = text(a, title, 19, t.text, true);
        pad(tt, 22, 18, 22, 6);
        s.add(tt);
        TextView b = text(a, body, 14, t.text2, false);
        pad(b, 22, 0, 22, 18);
        s.add(b);
        LinearLayout actions = row(a);
        actions.setGravity(Gravity.RIGHT);
        pad(actions, 14, 4, 14, 6);
        TextView cancel = textButton(a, t, a.getString(R.string.common_cancel), false, s::dismiss);
        TextView ok = textButton(a, t, positive, true, () -> {
            s.dismiss();
            onPositive.run();
        });
        actions.addView(cancel);
        actions.addView(ok);
        s.add(actions);
    }

    public static int systemBottomInset(Activity a) {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsets insets = a.getWindow().getDecorView().getRootWindowInsets();
            if (insets != null) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars());
                return i.bottom;
            }
        }
        return 0;
    }

    public static void smoothScrollTo(ScrollView sv, View target) {
        sv.post(() -> sv.smoothScrollTo(0, target.getTop()));
    }
}
